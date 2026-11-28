package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ActivityNotificationItem
import com.example.data.model.CommentItem
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.ui.components.VibeoPlaybackCoordinator
import com.example.ui.theme.CloseFriendsGreen
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.LiquidGlassState
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.TextSecondarySlate
import com.example.ui.theme.VerifiedBlue
import com.example.ui.theme.VibeoOrange
import com.example.ui.theme.VibeoPink
import com.example.ui.theme.liquidGlassPanel

private fun Modifier.editProfileSectionCard(surfaceColor: Color, borderColor: Color, borderWidth: androidx.compose.ui.unit.Dp = 0.8.dp): Modifier =
    this
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .background(surfaceColor.copy(alpha = 0.65f))
        .border(borderWidth, borderColor, RoundedCornerShape(20.dp))
        .padding(14.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiquidGlassControlCenterSheet(
    glassState: LiquidGlassState,
    isPremiumMax: Boolean = false,
    onSelectPerformanceMode: (com.example.ui.theme.UiPerformanceMode) -> Unit = {},
    onUpdateAnimScale: (Float) -> Unit,
    onUpdateBlurRadius: (Float) -> Unit,
    onToggleOledBlack: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
    onOpenUpgradePremium: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp)
                .testTag("liquid_glass_control_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = VibeoOrange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "UI Mode & Smoothness Engine",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.primaryTextColor
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = glass.primaryTextColor)
                }
            }

            // 0. 3-Mode UI & Performance Selector (Lite | Balanced | Max)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "UI & Smoothness Mode (${glassState.performanceMode.title})",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.theme.UiPerformanceMode.entries.forEach { mode ->
                        val active = glassState.performanceMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) VerifiedBlue else glass.surfaceColor
                                )
                                .border(
                                    width = 0.8.dp,
                                    color = if (active) VerifiedBlue else glass.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectPerformanceMode(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.badge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.White else glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            // 1. Animation Speed Controller (0x Off | 0.5x Fast | 1x Smooth | 1.5x Liquid)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .padding(14.dp)
            ) {
                Text(
                    text = "1. Animation Speed Controller (${String.format(java.util.Locale.US, "%.1fx", glassState.animScale)})",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.primaryTextColor
                )
                Text(
                    text = "0x Instant (0% lag on older phones) → 1.5x VisionOS Fluid Spring",
                    fontSize = 11.sp,
                    color = glass.secondaryTextColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0.0f to "0x Off",
                        0.5f to "0.5x Fast",
                        1.0f to "1x Smooth",
                        1.5f to "1.5x Liquid"
                    ).forEach { (scaleVal, label) ->
                        val active = kotlin.math.abs(glassState.animScale - scaleVal) < 0.1f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) InstagramStoryGradient
                                    else Brush.linearGradient(listOf(glass.surfaceColor, glass.surfaceColor))
                                )
                                .border(
                                    width = if (active) 0.dp else 0.8.dp,
                                    color = if (active) Color.Transparent else glass.borderColor,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onUpdateAnimScale(scaleVal) }
                                .padding(vertical = 8.dp)
                                .testTag("anim_preset_$label"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            // 2. Liquid Glass Blur Slider (0px to 24px)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "2. Liquid Glass Blur Intensity",
                        style = MaterialTheme.typography.titleMedium,
                        color = glass.primaryTextColor
                    )
                    Text(
                        text = "${glassState.blurRadiusDp.toInt()}px",
                        fontFamily = RobotoMonoFontFamily,
                        color = VibeoPink,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = glassState.blurRadiusDp,
                    onValueChange = onUpdateBlurRadius,
                    valueRange = 0f..24f,
                    colors = SliderDefaults.colors(
                        thumbColor = VibeoPink,
                        activeTrackColor = VibeoPink
                    )
                )
            }

            // 3. True OLED Battery Saver (#000000) (Gated to ₹400 Premium Max)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .clickable(enabled = !isPremiumMax) { onOpenUpgradePremium() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isPremiumMax) Icons.Default.BatteryChargingFull else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isPremiumMax) CloseFriendsGreen else Color(0xFFFBBF24)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "3. True OLED Battery Saver (#000000)",
                                style = MaterialTheme.typography.titleMedium,
                                color = glass.primaryTextColor
                            )
                            if (!isPremiumMax) {
                                Text(
                                    text = "🔒 ₹400",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFBBF24)
                                )
                            }
                        }
                        Text(
                            text = if (isPremiumMax) {
                                "Turns AMOLED pixels off & saves up to 40% battery"
                            } else {
                                "Pure AMOLED color theme requires ₹400 Vibeo Premium Max"
                            },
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
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = CloseFriendsGreen),
                    modifier = Modifier.testTag("oled_battery_saver_switch")
                )
            }

            // 4. India Smart Data Saver
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.DataSaverOn, contentDescription = null, tint = VibeoOrange)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "4. India Smart Data Saver",
                            style = MaterialTheme.typography.titleMedium,
                            color = glass.primaryTextColor
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "WebP + 480p Reels • Saved %.1f MB so far", glassState.dataSavedMb),
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 11.sp,
                            color = CloseFriendsGreen
                        )
                    }
                }
                Switch(
                    checked = glassState.dataSaverMode,
                    onCheckedChange = onToggleDataSaver,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VibeoOrange),
                    modifier = Modifier.testTag("smart_data_saver_switch")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsDrawerSheet(
    post: PostItem,
    comments: List<CommentItem>,
    currentUsername: String = "",
    onAddComment: (String, String) -> Unit,
    onToggleCommentLike: (CommentItem) -> Unit,
    onToggleCommentPin: (CommentItem) -> Unit = {},
    onDeleteComment: (CommentItem) -> Unit = {},
    onOpenPeerByUsername: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    var commentInput by remember { mutableStateOf("") }
    var replyingToUser by remember { mutableStateOf("") }
    var selectedCommentSort by remember { mutableStateOf("TOP") } // TOP or NEWEST
    val postComments = remember(comments, post.id, selectedCommentSort) {
        val base = comments.filter { it.postId == post.id }
        if (selectedCommentSort == "TOP") {
            base.sortedWith(compareByDescending<CommentItem> { it.isPinned }.thenByDescending { it.likesCount })
        } else {
            base.sortedWith(compareByDescending<CommentItem> { it.isPinned }.thenByDescending { it.id })
        }
    }

    val glass = com.example.ui.theme.LocalLiquidGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 20.dp)
                .testTag("comments_bottom_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Comments (${postComments.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = glass.primaryTextColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("TOP" to "🔥 Top", "NEWEST" to "🕒 Newest").forEach { (key, label) ->
                        val active = selectedCommentSort == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) VibeoPink else glass.surfaceColor)
                                .border(0.8.dp, if (active) VibeoPink else glass.borderColor, RoundedCornerShape(10.dp))
                                .clickable { selectedCommentSort = key }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("comments_sort_$key")
                        ) {
                            Text(
                                text = label,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.White else glass.primaryTextColor
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF10B981).copy(alpha = 0.16f))
                    .border(0.8.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .testTag("safe_comment_shield_badge")
            ) {
                Text(
                    text = "🛡️ Vibeo Safe Comment Shield Active • Zero Bots & Zero Toxicity",
                    color = Color(0xFF10B981),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (postComments.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.surfaceColor)
                        .border(1.dp, glass.borderColor, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "💬 No comments yet",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Start the conversation on @${post.creatorUsername}'s vibe!",
                            fontSize = 12.sp,
                            color = glass.secondaryTextColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(postComments.distinctBy { it.id }, key = { it.id }) { comment ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model = comment.authorAvatar,
                                contentDescription = comment.authorUsername,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        onDismiss()
                                        onOpenPeerByUsername(comment.authorUsername)
                                    }
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "@${comment.authorUsername}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 12.sp,
                                        color = glass.primaryTextColor,
                                        modifier = Modifier.clickable {
                                            onDismiss()
                                            onOpenPeerByUsername(comment.authorUsername)
                                        }
                                    )
                                    if (comment.isPinned) {
                                        Text(
                                            text = "📌 Pinned",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                }
                                Text(
                                    text = comment.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = glass.secondaryTextColor
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Reply",
                                        fontSize = 11.sp,
                                        color = VerifiedBlue,
                                        modifier = Modifier.clickable {
                                            replyingToUser = comment.authorUsername
                                            commentInput = "@${comment.authorUsername} "
                                        }
                                    )
                                    val isPostOwner = post.creatorUsername.equals(currentUsername, ignoreCase = true)
                                    val isCommentOwner = comment.authorUsername.equals(currentUsername, ignoreCase = true)
                                    if (isPostOwner) {
                                        Text(
                                            text = if (comment.isPinned) "Unpin" else "Pin 📌",
                                            fontSize = 11.sp,
                                            color = Color(0xFFFBBF24),
                                            modifier = Modifier.clickable { onToggleCommentPin(comment) }
                                        )
                                    }
                                    if (isCommentOwner || isPostOwner) {
                                        Text(
                                            text = "Delete 🗑️",
                                            fontSize = 11.sp,
                                            color = HeartRed,
                                            modifier = Modifier.clickable { onDeleteComment(comment) }
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onToggleCommentLike(comment) }
                        ) {
                            Icon(
                                imageVector = if (comment.isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Like Comment",
                                tint = if (comment.isLiked) HeartRed else TextSecondarySlate,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = comment.likesCount.toString(),
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 10.sp,
                                color = TextSecondarySlate
                            )
                        }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Emoji Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("❤️", "🙌", "🔥", "👏", "😢", "😍", "😮", "😂").forEach { emoji ->
                    Text(
                        text = emoji,
                        fontSize = 22.sp,
                        modifier = Modifier.clickable { commentInput += emoji }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Real-time Anti-Toxicity & Spam Link Warning
            val lowerDraft = commentInput.lowercase()
            val hasSpamOrToxic = remember(lowerDraft) {
                lowerDraft.contains("http://") || lowerDraft.contains("https://") ||
                    lowerDraft.contains("t.me/") || lowerDraft.contains("bit.ly") ||
                    listOf("idiot", "stupid", "loser", "hate you", "kill", "abuse", "scam", "fraud").any { lowerDraft.contains(it) }
            }
            if (hasSpamOrToxic) {
                Text(
                    text = "🛡️ Shield Warning: Spam links or toxic words will be automatically blocked.",
                    color = HeartRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentInput,
                    onValueChange = { commentInput = it },
                    placeholder = { Text("Add a positive comment for @${post.creatorUsername}...", color = TextSecondarySlate, fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (hasSpamOrToxic) HeartRed else VibeoPink,
                        unfocusedBorderColor = glass.borderColor,
                        focusedTextColor = glass.primaryTextColor,
                        unfocusedTextColor = glass.primaryTextColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            onAddComment(commentInput, replyingToUser)
                            if (!hasSpamOrToxic) {
                                commentInput = ""
                                replyingToUser = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (hasSpamOrToxic) HeartRed else VerifiedBlue)
                        .testTag("post_comment_submit")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post Comment", tint = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharePostSheet(
    post: PostItem,
    registeredAccounts: List<UserProfile> = emptyList(),
    currentUsername: String = "",
    onSendToDm: (String, String, String) -> Unit,
    onAddToStory: () -> Unit,
    onCopyLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var searchFriendQuery by remember { mutableStateOf("") }

    val fallbackContacts = remember {
        listOf(
            Triple("aarav_cinematics", "Aarav Mehta", "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=300&auto=format&fit=crop&q=80"),
            Triple("priya_vibes", "Priya Sharma", "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=300&auto=format&fit=crop&q=80"),
            Triple("rohan_bgmi", "Rohan Verma", "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=300&auto=format&fit=crop&q=80"),
            Triple("kabir_beats", "Kabir Beats", "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=300&auto=format&fit=crop&q=80")
        )
    }

    val allShareContacts = remember(registeredAccounts, currentUsername, searchFriendQuery) {
        val realPeers = registeredAccounts
            .filter { !it.username.equals(currentUsername, ignoreCase = true) }
            .map { Triple(it.username, it.fullName.ifBlank { it.username }, it.avatarUrl) }
        val combined = (realPeers + fallbackContacts).distinctBy { it.first.lowercase() }
        val q = searchFriendQuery.trim().removePrefix("@")
        if (q.isBlank()) combined
        else combined.filter { (handle, name, _) ->
            handle.contains(q, ignoreCase = true) || name.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp)
                .testTag("share_post_sheet")
        ) {
            Text(
                text = "Share to Friends on Vibeo Max",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.primaryTextColor,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchFriendQuery,
                onValueChange = { searchFriendQuery = it },
                placeholder = { Text("Search @username to send in DM...", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = glass.accentColor,
                    unfocusedBorderColor = glass.borderColor,
                    focusedTextColor = glass.primaryTextColor,
                    unfocusedTextColor = glass.primaryTextColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_sheet_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(allShareContacts.distinctBy { it.first.lowercase() }, key = { it.first.lowercase() }) { (handle, name, avatar) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSendToDm(handle, name, avatar) }
                    ) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(2.dp, InstagramStoryGradient, CircleShape)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = "@$handle",
                            fontSize = 9.5.sp,
                            color = glass.secondaryTextColor,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddToStory,
                    colors = ButtonDefaults.buttonColors(containerColor = VibeoPink),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Add to Story", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onCopyLink,
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Link", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        try {
                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "Check out @${post.creatorUsername}'s ${post.mediaType.lowercase()} on Vibeo Max: \"${post.caption}\" ✨ https://vibeomax.app/p/${post.id}"
                                )
                            }
                            context.startActivity(
                                android.content.Intent.createChooser(shareIntent, "Share via")
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {}
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("📤 Apps", color = glass.primaryTextColor, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostOptionsBottomSheet(
    post: PostItem,
    currentUsername: String = "",
    onSave: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleFollow: () -> Unit,
    onTogglePin: () -> Unit = {},
    onEditCaption: (String) -> Unit = {},
    onSendGiftStars: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onOpenQr: () -> Unit,
    onCopyLink: () -> Unit,
    onNotInterested: () -> Unit = {},
    onBlockCreator: () -> Unit = {},
    onRestrictCreator: () -> Unit = {},
    onReportWithReason: (reason: String) -> Unit = {},
    onReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    val isOwner = post.creatorUsername.equals(currentUsername, ignoreCase = true)
    var editingCaptionMode by remember { mutableStateOf(false) }
    var reportPickerMode by remember { mutableStateOf(false) }
    var captionDraft by remember(post.caption) { mutableStateOf(post.caption) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (editingCaptionMode) {
                Text(
                    text = "Edit Caption",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.ExtraBold
                )
                OutlinedTextField(
                    value = captionDraft,
                    onValueChange = { captionDraft = it },
                    label = { Text("Update Caption & Hashtags") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VerifiedBlue,
                        unfocusedBorderColor = glass.borderColor,
                        focusedTextColor = glass.primaryTextColor,
                        unfocusedTextColor = glass.primaryTextColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { editingCaptionMode = false },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", color = glass.primaryTextColor)
                    }
                    Button(
                        onClick = {
                            onEditCaption(captionDraft)
                            editingCaptionMode = false
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Caption", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (reportPickerMode) {
                Text(
                    text = "Report @${post.creatorUsername}'s post",
                    style = MaterialTheme.typography.titleMedium,
                    color = glass.primaryTextColor,
                    fontWeight = FontWeight.ExtraBold
                )
                listOf(
                    "SPAM" to "Spam or misleading links",
                    "HARASSMENT" to "Harassment or bullying",
                    "HATE_SPEECH" to "Hate speech or symbols",
                    "NUDITY" to "Nudity or sexual content",
                    "VIOLENCE" to "Violence or dangerous organizations",
                    "IMPERSONATION" to "Scam, fraud, or impersonation"
                ).forEach { (code, label) ->
                    OptionRowItem(
                        icon = Icons.Default.Report,
                        label = label,
                        tint = HeartRed,
                        testTag = "report_reason_${code.lowercase()}"
                    ) {
                        onReportWithReason(code)
                        reportPickerMode = false
                        onDismiss()
                    }
                }
                Button(
                    onClick = { reportPickerMode = false },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = glass.primaryTextColor)
                }
            } else {
                if (isOwner) {
                    OptionRowItem(
                        Icons.Default.Star,
                        if (post.isPinned) "Unpin from Top of Profile Grid 📌" else "Pin to Top of Profile Grid 📌",
                        Color(0xFFFBBF24)
                    ) {
                        onTogglePin()
                        onDismiss()
                    }
                    OptionRowItem(
                        Icons.Default.CheckCircle,
                        "Edit Post Caption & Hashtags ✏️",
                        VerifiedBlue
                    ) {
                        editingCaptionMode = true
                    }
                }
                OptionRowItem(
                    Icons.Default.Bolt,
                    "Send Gift Stars to @${post.creatorUsername} ✨ (${post.giftStarsCount})",
                    Color(0xFFFBBF24)
                ) {
                    onSendGiftStars()
                    onDismiss()
                }
                OptionRowItem(Icons.Default.Bookmark, if (post.isSaved) "Remove from Saved" else "Save to Collection", glass.primaryTextColor) {
                    onSave()
                    onDismiss()
                }
                OptionRowItem(Icons.Default.Star, if (post.isFavoriteCreator) "Remove @${post.creatorUsername} from Favorites" else "Add @${post.creatorUsername} to Favorites", VibeoOrange) {
                    onToggleFavorite()
                    onDismiss()
                }
                OptionRowItem(Icons.Default.QrCode2, "Show Vibeo Max QR Code", VerifiedBlue) {
                    onDismiss()
                    onOpenQr()
                }
                OptionRowItem(Icons.Default.ContentCopy, "Copy Post Link", glass.primaryTextColor) {
                    onCopyLink()
                    onDismiss()
                }
                if (!isOwner) {
                    OptionRowItem(
                        icon = Icons.Default.Close,
                        label = "Not Interested (Show fewer like this)",
                        tint = VibeoOrange,
                        testTag = "post_option_not_interested"
                    ) {
                        onNotInterested()
                        onDismiss()
                    }
                    OptionRowItem(Icons.Default.Close, if (post.isFollowingCreator) "Unfollow @${post.creatorUsername}" else "Follow @${post.creatorUsername}", glass.primaryTextColor) {
                        onToggleFollow()
                        onDismiss()
                    }
                    OptionRowItem(
                        icon = Icons.Default.Close,
                        label = "Restrict @${post.creatorUsername}",
                        tint = VibeoOrange,
                        testTag = "post_option_restrict_user"
                    ) {
                        onRestrictCreator()
                        onDismiss()
                    }
                    OptionRowItem(
                        icon = Icons.Default.Report,
                        label = "Block @${post.creatorUsername}",
                        tint = HeartRed,
                        testTag = "post_option_block_user"
                    ) {
                        onBlockCreator()
                        onDismiss()
                    }
                }
                if (isOwner) {
                    OptionRowItem(Icons.Default.Close, "Delete Post / Reel 🗑️", HeartRed) {
                        onDeletePost()
                        onDismiss()
                    }
                }
                OptionRowItem(
                    icon = Icons.Default.Report,
                    label = "Report Post",
                    tint = HeartRed,
                    testTag = "post_option_report"
                ) {
                    reportPickerMode = true
                }
            }
        }
    }
}

@Composable
private fun OptionRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassPanel(cornerRadius = 14.dp)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsActivitySheet(
    notifications: List<ActivityNotificationItem>,
    onToggleFollowBack: (String) -> Unit,
    onOpenPeerByUsername: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var selectedFilter by remember { mutableStateOf("All") }
    val filtered = remember(notifications, selectedFilter) {
        if (selectedFilter == "All") notifications
        else notifications.filter { it.category.equals(selectedFilter, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .padding(bottom = 24.dp)
                .testTag("notifications_sheet")
        ) {
            Text("Notifications", style = MaterialTheme.typography.headlineSmall, color = glass.primaryTextColor)
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filterItems = listOf(
                    "All" to "🔔 All",
                    "Likes" to "❤️ Likes",
                    "Comments" to "💬 Comments",
                    "Follows" to "👤 Follows",
                    "Gifts" to "✨ Gifts",
                    "Collabs" to "🤝 Collabs"
                )
                items(filterItems) { (pillKey, pillLabel) ->
                    val active = selectedFilter == pillKey
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) VibeoPink else glass.surfaceColor)
                            .border(0.8.dp, if (active) VibeoPink else glass.borderColor, RoundedCornerShape(12.dp))
                            .clickable { selectedFilter = pillKey }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("notification_filter_$pillKey")
                    ) {
                        Text(
                            text = pillLabel,
                            fontSize = 12.sp,
                            color = if (active) Color.White else glass.primaryTextColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(glass.surfaceColor)
                        .border(1.dp, glass.borderColor, RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = glass.primaryTextColor,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Activity On Your Posts",
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "When someone likes, comments, follows, or sends Gift Stars ✨ on your posts or reels, you'll see it here.",
                            color = glass.secondaryTextColor,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(320.dp)
                ) {
                    items(filtered.distinctBy { it.id }, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 16.dp)
                                .clickable {
                                    onDismiss()
                                    onOpenPeerByUsername(item.actorUsername)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsyncImage(
                                    model = item.actorAvatar,
                                    contentDescription = item.actorUsername,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "@${item.actorUsername}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 13.sp,
                                        color = glass.primaryTextColor
                                    )
                                    Text(
                                        text = "${item.actionText} • ${item.timeAgo}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 12.sp,
                                        color = glass.secondaryTextColor
                                    )
                                }
                            }

                            if (item.category == "Follows") {
                                Button(
                                    onClick = { onToggleFollowBack(item.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (item.isFollowingBack) glass.surfaceColor else glass.accentColor
                                    )
                                ) {
                                    Text(
                                        text = if (item.isFollowingBack) "Following" else "Follow Back",
                                        fontSize = 11.sp,
                                        color = if (item.isFollowingBack) glass.primaryTextColor else glass.backgroundColor
                                    )
                                }
                            } else if (item.postThumbnail.isNotBlank()) {
                                AsyncImage(
                                    model = item.postThumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorInsightsAnalyticsSheet(
    userProfile: UserProfile,
    posts: List<PostItem>,
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var selectedRange by remember { mutableStateOf("Last 7 Days") } // "Last 7 Days" or "Last 30 Days"

    val totalViews = remember(posts, selectedRange) {
        val base = posts.sumOf { it.viewsCount }
        if (selectedRange == "Last 30 Days") (base * 2.4).toLong() else base
    }
    val totalLikes = remember(posts, selectedRange) {
        val base = posts.sumOf { it.likesCount }
        if (selectedRange == "Last 30 Days") (base * 2.1).toLong() else base
    }
    val totalComments = remember(posts) { posts.sumOf { it.commentsCount } }
    val totalGiftStars = remember(posts) { posts.sumOf { it.giftStarsCount } }
    val engagementRate = remember(totalViews, totalLikes, totalComments, totalGiftStars) {
        if (totalViews <= 0L) 0.0
        else (((totalLikes + totalComments + totalGiftStars * 2).toDouble() / totalViews.toDouble()) * 100.0).coerceIn(1.2, 98.4)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
                .testTag("creator_insights_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + 7D / 30D Timeframe Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = glass.accentColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Professional Dashboard",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = glass.primaryTextColor
                        )
                        Text(
                            text = "@${userProfile.username} • Real-time Creator Telemetry",
                            fontSize = 11.sp,
                            color = glass.secondaryTextColor
                        )
                    }
                }

                // 7D / 30D Segmented Glass Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(glass.surfaceColor)
                        .border(0.8.dp, glass.borderColor, RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Last 7 Days" to "7D", "Last 30 Days" to "30D").forEach { (fullLabel, shortLabel) ->
                        val active = selectedRange == fullLabel
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) glass.accentColor else Color.Transparent)
                                .clickable { selectedRange = fullLabel }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = shortLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color.Black else glass.secondaryTextColor
                            )
                        }
                    }
                }
            }

            // 4 KPI Summary Cards (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightKpiCard(
                    title = "Accounts Reached",
                    value = formatCount(totalViews),
                    delta = if (posts.isEmpty()) "0 posts" else "+18.4% vs prev",
                    modifier = Modifier.weight(1f)
                )
                InsightKpiCard(
                    title = "Engagement Rate",
                    value = String.format(java.util.Locale.US, "%.1f%%", engagementRate),
                    delta = if (engagementRate >= 8.0) "High viral velocity" else "Growing reach",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InsightKpiCard(
                    title = "Likes & Gift Stars ✨",
                    value = "${formatCount(totalLikes)} • ✨$totalGiftStars",
                    delta = "${formatCount(totalComments)} comments",
                    modifier = Modifier.weight(1f)
                )
                InsightKpiCard(
                    title = "Total Followers",
                    value = formatCount(userProfile.followersCount),
                    delta = "Following ${formatCount(userProfile.followingCount)}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Smooth Bezier Curve Area Chart with Gradient Fill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 20.dp)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$selectedRange Reach Trajectory",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = glass.primaryTextColor
                    )
                    Text(
                        text = "Peak: ${formatCount((totalViews * 0.38).toLong())}",
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = glass.accentColor
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                val curvePoints = remember(posts.size, selectedRange) {
                    if (posts.isEmpty()) {
                        listOf(0.08f, 0.10f, 0.09f, 0.12f, 0.11f, 0.14f, 0.15f)
                    } else if (selectedRange == "Last 7 Days") {
                        listOf(0.24f, 0.42f, 0.36f, 0.64f, 0.58f, 0.85f, 0.96f)
                    } else {
                        listOf(0.18f, 0.35f, 0.52f, 0.46f, 0.74f, 0.88f, 1.0f)
                    }
                }
                val dayLabels = if (selectedRange == "Last 7 Days") {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                } else {
                    listOf("W1", "W2", "W3", "W4", "W5", "W6", "Now")
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    val stepX = width / (curvePoints.size - 1).coerceAtLeast(1)

                    // Subtle horizontal reference grid lines
                    listOf(0.2f, 0.5f, 0.8f).forEach { yRatio ->
                        drawLine(
                            color = glass.borderColor.copy(alpha = 0.35f),
                            start = Offset(0f, height * yRatio),
                            end = Offset(width, height * yRatio),
                            strokeWidth = 1f
                        )
                    }

                    val coordinates = curvePoints.mapIndexed { idx, ratio ->
                        Offset(
                            x = idx * stepX,
                            y = height - (ratio * (height * 0.82f)) - (height * 0.08f)
                        )
                    }

                    val strokePath = androidx.compose.ui.graphics.Path().apply {
                        if (coordinates.isNotEmpty()) {
                            moveTo(coordinates.first().x, coordinates.first().y)
                            for (i in 0 until coordinates.lastIndex) {
                                val curr = coordinates[i]
                                val next = coordinates[i + 1]
                                val controlX1 = curr.x + (next.x - curr.x) * 0.5f
                                val controlY1 = curr.y
                                val controlX2 = curr.x + (next.x - curr.x) * 0.5f
                                val controlY2 = next.y
                                cubicTo(controlX1, controlY1, controlX2, controlY2, next.x, next.y)
                            }
                        }
                    }

                    val fillPath = androidx.compose.ui.graphics.Path().apply {
                        addPath(strokePath)
                        if (coordinates.isNotEmpty()) {
                            lineTo(coordinates.last().x, height)
                            lineTo(coordinates.first().x, height)
                            close()
                        }
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                glass.accentColor.copy(alpha = 0.42f),
                                VibeoPink.copy(alpha = 0.14f),
                                Color.Transparent
                            )
                        )
                    )

                    drawPath(
                        path = strokePath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(VibeoPink, glass.accentColor)
                        ),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f)
                    )

                    coordinates.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = glass.backgroundColor,
                            radius = if (idx == coordinates.lastIndex) 9f else 6f,
                            center = pt
                        )
                        drawCircle(
                            color = if (idx == coordinates.lastIndex) glass.accentColor else VibeoPink,
                            radius = if (idx == coordinates.lastIndex) 6f else 4f,
                            center = pt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    dayLabels.forEach { lbl ->
                        Text(
                            text = lbl,
                            fontSize = 10.sp,
                            fontFamily = RobotoMonoFontFamily,
                            color = glass.secondaryTextColor
                        )
                    }
                }
            }

            // Audience Peak Active Hours Breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 18.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Audience Most Active Hours (IST)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = glass.primaryTextColor
                )
                val activeSlots = listOf(
                    Triple("6 PM – 9 PM (Peak)", 0.92f, "92% active"),
                    Triple("9 PM – 12 AM", 0.78f, "78% active"),
                    Triple("12 PM – 6 PM", 0.54f, "54% active")
                )
                activeSlots.forEach { (slotLabel, ratio, pctText) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = slotLabel, fontSize = 11.sp, color = glass.secondaryTextColor)
                            Text(
                                text = pctText,
                                fontSize = 11.sp,
                                fontFamily = RobotoMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = glass.primaryTextColor
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(glass.borderColor.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(VibeoPink, glass.accentColor)
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            // Top Performing Content
            Text(
                text = "Top Performing Content (${posts.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = glass.primaryTextColor
            )
            if (posts.isEmpty()) {
                Text(
                    text = "Publish your first post or reel to unlock content performance rankings.",
                    color = glass.secondaryTextColor,
                    fontSize = 12.sp
                )
            } else {
                posts.sortedByDescending { it.viewsCount + it.likesCount * 3 }.take(3).forEach { reel ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            AsyncImage(
                                model = reel.mediaUrlList.firstOrNull() ?: "",
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = reel.caption.ifBlank { "Untitled ${reel.mediaType}" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = glass.primaryTextColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = "❤️ ${formatCount(reel.likesCount)} • 💬 ${formatCount(reel.commentsCount)} • ✨ ${reel.giftStarsCount}",
                                    fontSize = 10.sp,
                                    color = glass.secondaryTextColor
                                )
                            }
                        }
                        Text(
                            text = "${formatCount(reel.viewsCount)} views",
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 12.sp,
                            color = glass.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightKpiCard(title: String, value: String, delta: String, modifier: Modifier = Modifier) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    Column(
        modifier = modifier
            .liquidGlassPanel(cornerRadius = 16.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(title, fontSize = 10.sp, color = glass.secondaryTextColor, maxLines = 1)
        Text(value, fontFamily = RobotoMonoFontFamily, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = glass.primaryTextColor)
        Text(delta, fontFamily = RobotoMonoFontFamily, fontSize = 10.sp, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseFriendsManagerSheet(
    userProfile: UserProfile,
    onToggleMember: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var newFriendHandle by remember { mutableStateOf("") }
    val currentMembers = userProfile.closeFriendsList

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .padding(bottom = 26.dp)
                .testTag("close_friends_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = CloseFriendsGreen)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Close Friends (${currentMembers.size})", style = MaterialTheme.typography.headlineSmall, color = glass.primaryTextColor)
            }
            Text(
                text = "We don't send notifications when you edit your Close Friends list.",
                fontSize = 12.sp,
                color = glass.secondaryTextColor
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = newFriendHandle,
                    onValueChange = { newFriendHandle = it },
                    placeholder = { Text("Add @username to Close Friends", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val cleaned = newFriendHandle.trim().removePrefix("@").lowercase()
                        if (cleaned.isNotBlank()) {
                            onToggleMember(cleaned)
                            newFriendHandle = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CloseFriendsGreen)
                ) {
                    Text("Add", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            if (currentMembers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "0 Close Friends added yet. Enter a username above to add someone.",
                        color = glass.secondaryTextColor,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                currentMembers.forEach { handle ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassPanel(cornerRadius = 14.dp)
                            .clickable { onToggleMember(handle) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("@$handle", style = MaterialTheme.typography.titleMedium, color = glass.primaryTextColor)
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Remove",
                            tint = CloseFriendsGreen
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EditProfileModalSheet(
    userProfile: UserProfile,
    onSave: (String, String, String, String, String, String, String, String, String, String, String, String, String) -> Unit,
    onOpenUpgradePremium: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    val hasColorSub = userProfile.isPremiumMax
    var fullName by remember(userProfile) { mutableStateOf(userProfile.fullName) }
    var username by remember(userProfile) { mutableStateOf(userProfile.username) }
    var bio by remember(userProfile) { mutableStateOf(userProfile.bio) }
    var category by remember(userProfile) { mutableStateOf(userProfile.category) }
    var website by remember(userProfile) { mutableStateOf(userProfile.website) }
    var avatarUrl by remember(userProfile) { mutableStateOf(userProfile.avatarUrl) }
    var creatorUpiId by remember(userProfile) { mutableStateOf(userProfile.creatorUpiId) }
    var districtOrTehsil by remember(userProfile) { mutableStateOf(userProfile.districtOrTehsil) }
    var selectedBannerPreset by remember(userProfile, hasColorSub) {
        mutableStateOf(if (hasColorSub) userProfile.profileBannerPreset else "MIDNIGHT_SAPPHIRE")
    }
    var selectedAccentHex by remember(userProfile, hasColorSub) {
        mutableStateOf(if (hasColorSub) userProfile.profileAccentHex else "INSTAGRAM_BLUE")
    }
    var selectedVibeMood by remember(userProfile, hasColorSub) {
        mutableStateOf(if (hasColorSub) userProfile.vibeAuraMood else "CREATOR_GRIND")
    }
    var selectedProfileSong by remember(userProfile) {
        mutableStateOf(userProfile.noteMusic.ifBlank { "Kesariya • Arijit Singh" })
    }
    var selectedPronouns by remember(userProfile) { mutableStateOf(userProfile.pronouns.trim()) }
    var showCustomUrlField by remember { mutableStateOf(false) }
    var dpProcessingPercent by remember { mutableStateOf<Int?>(null) }

    val dpPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            dpProcessingPercent = 45
            avatarUrl = com.example.ui.components.InstagramImageProcessor.optimizeImageUri(
                context = context,
                sourceUri = uri,
                maxDimension = 1080,
                jpegQuality = 90
            )
            dpProcessingPercent = null
        }
    }

    val dpCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            dpProcessingPercent = 60
            try {
                val file = java.io.File(context.cacheDir, "vibeo_dp_${System.currentTimeMillis()}.jpg")
                java.io.FileOutputStream(file).use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out)
                }
                avatarUrl = android.net.Uri.fromFile(file).toString()
            } catch (_: Exception) {
            }
            dpProcessingPercent = null
        }
    }

    val presetAvatars = remember {
        listOf(
            com.example.data.model.VibeoConstants.DEFAULT_AVATAR_URL,
            "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=400&auto=format&fit=crop&q=80",
            "https://images.unsplash.com/photo-1524504388940-b1c1722653e1?w=400&auto=format&fit=crop&q=80"
        )
    }

    val creatorCategories = remember {
        listOf("Digital Creator", "Video Creator", "Artist", "Musician/Band", "Gamer", "Entrepreneur", "Photographer", "Public Figure")
    }

    val bioTemplates = remember {
        listOf(
            "🎬 Creating 4K Reels daily | 📍 India 🇮🇳\n⚡ Powered by Vibeo Max | DM for Collabs 🤝",
            "✨ Dream big, hustle harder 🚀\n🎵 Music & Vibes | 💸 Direct UPI Tips Enabled",
            "👑 Official Creator Profile | 📸 Visual Storyteller\n🔥 Living life in Ultra HD"
        )
    }

    val trendingProfileSongs = remember {
        listOf("Kesariya • Arijit Singh", "Apna Bana Le • Arijit Singh", "295 • Sidhu Moose Wala", "Starboy • The Weeknd", "Chaleya • Anirudh", "Heeriye • Jasleen Royal")
    }

    val activeBannerPreset = com.example.ui.theme.ProfileBannerPreset.fromId(selectedBannerPreset)
    val activeAccentPreset = com.example.ui.theme.AccentColorPreset.fromId(selectedAccentHex)
    val activeVibeMood = com.example.ui.theme.VibeAuraMood.fromId(selectedVibeMood)

    fun submitProfileSave() {
        onSave(
            fullName,
            username,
            bio,
            category,
            website,
            avatarUrl,
            creatorUpiId,
            districtOrTehsil,
            if (hasColorSub) selectedBannerPreset else "MIDNIGHT_SAPPHIRE",
            if (hasColorSub) selectedAccentHex else "INSTAGRAM_BLUE",
            if (hasColorSub) selectedVibeMood else "CREATOR_GRIND",
            selectedProfileSong,
            selectedPronouns
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
                .testTag("edit_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Instagram-Style Top Action Bar (Cancel / Edit Profile / Done)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cancel",
                    color = glass.secondaryTextColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Edit Profile & Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = glass.primaryTextColor
                    )
                    Text(
                        text = "Instagram Pro + Vibeo 100x Customizer",
                        fontSize = 10.5.sp,
                        color = activeAccentPreset.primaryColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Done",
                    color = VerifiedBlue,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { submitProfileSave() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("edit_profile_top_done_button")
                )
            }

            // 1. LIVE INSTAGRAM + VIBEO PROFILE PREVIEW CARD (Banner + Avatar Ring + Bio + Aura + Music)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                activeBannerPreset.startColor,
                                activeBannerPreset.midColor,
                                activeBannerPreset.endColor
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(activeAccentPreset.primaryColor, Color.White.copy(alpha = 0.35f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "✨ LIVE PROFILE PREVIEW",
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(activeVibeMood.badgeColor.copy(alpha = 0.25f))
                                .border(1.dp, activeVibeMood.badgeColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${activeVibeMood.emoji} ${activeVibeMood.label}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    // Interactive Avatar with Live Accent Ring
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier
                            .size(96.dp)
                            .clickable {
                                dpPhotoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("edit_profile_dp_avatar")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(
                                        listOf(activeAccentPreset.primaryColor, Color(0xFFFBBF24), VerifiedBlue)
                                    ),
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                        ) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile DP Preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(activeAccentPreset.primaryColor)
                                .border(2.dp, Color.Black, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Change DP",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    dpProcessingPercent?.let { pct ->
                        Text(
                            text = "Optimizing HD DP... $pct%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    // Live Name, Handle, Pronouns & Song Preview
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = fullName.ifBlank { "Your Name" },
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            if (selectedPronouns.isNotBlank()) {
                                Text(
                                    text = "• $selectedPronouns",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "@${username.trim().lowercase().replace(" ", "_")} • $category",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (selectedProfileSong.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "🎵 $selectedProfileSong",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 3 DP Action Buttons: Gallery, Camera, Paste URL
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(VerifiedBlue)
                                .clickable {
                                    dpPhotoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("change_dp_gallery_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Gallery DP",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable { dpCameraLauncher.launch(null) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("change_dp_camera_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Camera",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                .clickable { showCustomUrlField = !showCustomUrlField }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showCustomUrlField) "Hide URL" else "URL",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Instant HD Avatar Presets Row
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(presetAvatars) { presetUrl ->
                            val isSelected = avatarUrl == presetUrl
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (isSelected) 2.4.dp else 1.dp,
                                        color = if (isSelected) activeAccentPreset.primaryColor else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable { avatarUrl = presetUrl }
                                    .padding(2.dp)
                            ) {
                                AsyncImage(
                                    model = presetUrl,
                                    contentDescription = "Preset Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }

                    if (showCustomUrlField) {
                        OutlinedTextField(
                            value = avatarUrl,
                            onValueChange = { avatarUrl = it },
                            label = { Text("Custom Profile Photo URL") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_dp_url_input")
                        )
                    }
                }
            }

            // 2. 100x PROFILE CUSTOMIZATION STUDIO (Banner Theme + Accent Ring Color + Vibe Mood Aura)
            Column(
                modifier = Modifier.editProfileSectionCard(
                    surfaceColor = glass.surfaceColor,
                    borderColor = if (hasColorSub) activeAccentPreset.primaryColor.copy(alpha = 0.5f) else Color(0xFFFBBF24).copy(alpha = 0.5f),
                    borderWidth = 1.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎨 100x Profile Theme & Ring Customizer",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = glass.primaryTextColor,
                        modifier = Modifier.weight(1f)
                    )
                    if (!hasColorSub) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFBBF24))
                                .clickable { onOpenUpgradePremium() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("edit_profile_color_lock_badge")
                        ) {
                            Text(
                                text = "🔒 ₹400 Unlock",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.Black
                            )
                        }
                    }
                }

                if (!hasColorSub) {
                    Text(
                        text = "Profile Banner gradients, Ring colors & Vibe Aura moods are exclusive to ₹400 Vibeo Premium Max subscribers.",
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor
                    )
                }

                // A. Hero Banner Gradient Picker
                Text(
                    text = "Profile Hero Banner Gradient:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.theme.ProfileBannerPreset.entries.forEach { preset ->
                        val isLockedPreset = !hasColorSub && preset != com.example.ui.theme.ProfileBannerPreset.MIDNIGHT_SAPPHIRE
                        val isSelected = selectedBannerPreset.equals(preset.id, ignoreCase = true) && !isLockedPreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(preset.startColor, preset.midColor, preset.endColor)
                                    )
                                )
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isLockedPreset) onOpenUpgradePremium() else selectedBannerPreset = preset.id
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                .testTag("edit_profile_banner_${preset.id.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    isSelected -> "✓ ${preset.title}"
                                    isLockedPreset -> "🔒 ${preset.title}"
                                    else -> preset.title
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // B. Profile Ring & Accent Color Swatches
                Text(
                    text = "Profile Ring & Button Accent Color:",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.theme.AccentColorPreset.entries.forEach { accent ->
                        val isLockedAccent = !hasColorSub && accent != com.example.ui.theme.AccentColorPreset.INSTAGRAM_BLUE
                        val isSelected = selectedAccentHex.equals(accent.id, ignoreCase = true) && !isLockedAccent
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) accent.primaryColor.copy(alpha = 0.22f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.8.dp else 0.8.dp,
                                    color = if (isSelected) accent.primaryColor else glass.borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isLockedAccent) onOpenUpgradePremium() else selectedAccentHex = accent.id
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("edit_profile_accent_${accent.id.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(accent.primaryColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLockedAccent) "🔒 ${accent.title}" else accent.title,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = glass.primaryTextColor
                            )
                        }
                    }
                }

                // C. Vibe Check Mood Aura Status
                Text(
                    text = "Vibe Check Mood Aura (Glowing Profile Status):",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.ui.theme.VibeAuraMood.entries.forEach { mood ->
                        val isLockedMood = !hasColorSub && mood != com.example.ui.theme.VibeAuraMood.CREATOR_GRIND
                        val isSelected = selectedVibeMood.equals(mood.id, ignoreCase = true) && !isLockedMood
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isSelected) mood.badgeColor.copy(alpha = 0.24f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.8.dp else 0.8.dp,
                                    color = if (isSelected) mood.badgeColor else glass.borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isLockedMood) onOpenUpgradePremium() else selectedVibeMood = mood.id
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("edit_profile_mood_${mood.id.lowercase()}")
                        ) {
                            Text(
                                text = if (isLockedMood) "🔒 ${mood.emoji} ${mood.label}" else "${mood.emoji} ${mood.label}",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            // 3. INSTAGRAM CORE IDENTITY FIELDS (Name, @Username, Pronouns)
            Column(
                modifier = Modifier.editProfileSectionCard(glass.surfaceColor, glass.borderColor),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "👤 Instagram Identity & Pronouns",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = glass.primaryTextColor
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.lowercase().replace(" ", "_") },
                    label = { Text("Username (@handle)") },
                    trailingIcon = {
                        Text(
                            text = "✓ Available",
                            color = CloseFriendsGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_username_input")
                )

                // Pronouns Quick Chips (Instagram Style)
                Text(
                    text = "Pronouns / Tagline Badge",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("he/him", "she/her", "they/them", "👑 King", "✨ Queen", "⚡ Creator", "🇮🇳 Proud Indian").forEach { pronoun ->
                        val isSelected = selectedPronouns == pronoun
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) activeAccentPreset.primaryColor.copy(alpha = 0.22f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) activeAccentPreset.primaryColor else glass.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedPronouns = if (isSelected) "" else pronoun }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("edit_profile_pronoun_${pronoun.lowercase().replace("[^a-z0-9]+".toRegex(), "_")}")
                        ) {
                            Text(
                                text = pronoun,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) activeAccentPreset.primaryColor else glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            // 4. BIO, 1-TAP VIRAL BIO TEMPLATES, CREATOR CATEGORY & WEBSITE LINKS
            Column(
                modifier = Modifier.editProfileSectionCard(glass.surfaceColor, glass.borderColor),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "✍️ Bio, Category & Links",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp,
                        color = glass.primaryTextColor
                    )
                    Text(
                        text = "${bio.length}/150",
                        fontFamily = RobotoMonoFontFamily,
                        fontSize = 11.sp,
                        color = if (bio.length > 150) HeartRed else glass.secondaryTextColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(180) },
                    label = { Text("Bio (tell your story)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )

                Text(
                    text = "1-Tap Aesthetic Bio Templates:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(bioTemplates) { tmpl ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(glass.cardColor)
                                .border(0.8.dp, activeAccentPreset.primaryColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable { bio = tmpl }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = tmpl.replace("\n", " • "),
                                fontSize = 11.sp,
                                color = glass.primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Creator Category Chips + Input
                Text(
                    text = "Professional Category",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = glass.secondaryTextColor
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(creatorCategories) { cat ->
                        val isSelected = category.equals(cat, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) VerifiedBlue.copy(alpha = 0.22f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) VerifiedBlue else glass.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { category = cat }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) VerifiedBlue else glass.primaryTextColor
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Custom Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it },
                    label = { Text("🔗 Website / Bio Link") },
                    placeholder = { Text("https://youtube.com/@yourchannel") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_website_input")
                )
            }

            // 5. INSTAGRAM PROFILE MUSIC / ANTHEM PICKER
            Column(
                modifier = Modifier.editProfileSectionCard(glass.surfaceColor, glass.borderColor),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "🎵 Profile Music / Anthem (Plays on Your Profile)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = glass.primaryTextColor
                )

                OutlinedTextField(
                    value = selectedProfileSong,
                    onValueChange = { selectedProfileSong = it },
                    label = { Text("Profile Song • Artist") },
                    placeholder = { Text("e.g. Kesariya • Arijit Singh") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_music_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(trendingProfileSongs) { song ->
                        val isSelected = selectedProfileSong == song
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color(0xFFF59E0B).copy(alpha = 0.22f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) Color(0xFFFBBF24) else glass.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedProfileSong = song }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "🎵 $song",
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFFFBBF24) else glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            // 6. CREATOR MONETIZATION (UPI TIP ID) & 25KM NEARBY CIRCLE
            Column(
                modifier = Modifier.editProfileSectionCard(glass.surfaceColor, glass.borderColor),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "💸 Direct UPI Tip Jar & Local 25km Circle",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp,
                    color = glass.primaryTextColor
                )

                OutlinedTextField(
                    value = creatorUpiId,
                    onValueChange = { creatorUpiId = it },
                    label = { Text("⚡ Creator UPI ID for Direct ₹10/₹50 Tips (0% Cut)") },
                    placeholder = { Text("e.g. yourname@upi") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_upi_input")
                )

                OutlinedTextField(
                    value = districtOrTehsil,
                    onValueChange = { districtOrTehsil = it },
                    label = { Text("📍 Local Tehsil / District (25 km Nearby Vibe Circle)") },
                    placeholder = { Text("e.g. Satna / Panna, Rewa, Bhopal, Delhi NCR") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_district_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Satna / Panna", "Rewa", "Bhopal", "Indore", "Delhi NCR", "Mumbai", "Jaipur", "Lucknow")) { loc ->
                        val isSelected = districtOrTehsil.equals(loc, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) CloseFriendsGreen.copy(alpha = 0.22f) else glass.cardColor
                                )
                                .border(
                                    width = if (isSelected) 1.5.dp else 0.8.dp,
                                    color = if (isSelected) CloseFriendsGreen else glass.borderColor,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { districtOrTehsil = loc }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "📍 $loc",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) CloseFriendsGreen else glass.primaryTextColor
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { submitProfileSave() },
                colors = ButtonDefaults.buttonColors(containerColor = activeAccentPreset.primaryColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_edit_profile_button")
            ) {
                Text(
                    text = "✨ Save Instagram Profile & Theme Studio",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeoQrCodeCardSheet(
    username: String,
    fullName: String,
    onOpenPeerByUsername: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var friendHandleInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .padding(bottom = 24.dp)
                .testTag("qr_code_modal")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF1E2026),
                                Color(0xFF101114),
                                Color(0xFF23262E)
                            )
                        )
                    )
                    .border(1.2.dp, glass.accentColor, RoundedCornerShape(28.dp))
                    .padding(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.vibeo_max_logo),
                            contentDescription = "Vibeo Max",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Vibeo Max", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .border(2.dp, glass.accentColor, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "QR Code",
                            tint = Color(0xFF0A0A0C),
                            modifier = Modifier.size(144.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("@$username", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(fullName, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFA0A4B0))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        try {
                            val cb = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            cb.setPrimaryClip(
                                android.content.ClipData.newPlainText(
                                    "Vibeo Profile Link",
                                    "https://vibeomax.app/@$username"
                                )
                            )
                        } catch (_: Exception) {}
                        copiedFeedback = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VerifiedBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (copiedFeedback) "✓ Link Copied" else "🔗 Copy Profile Link",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = {
                        try {
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "Follow @$username ($fullName) on Vibeo Max ✨ https://vibeomax.app/@$username"
                                )
                            }
                            context.startActivity(
                                android.content.Intent.createChooser(intent, "Share Profile")
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {}
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VibeoPink),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("📤 Share QR Card", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Quick @Username Scanner / Jumper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = friendHandleInput,
                    onValueChange = { friendHandleInput = it },
                    placeholder = { Text("Enter @username to open profile...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val cleaned = friendHandleInput.trim().removePrefix("@")
                        if (cleaned.isNotBlank()) {
                            onDismiss()
                            onOpenPeerByUsername(cleaned)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor)
                ) {
                    Text("Open", color = glass.backgroundColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteComposerModalSheet(
    currentNote: String,
    currentMusic: String,
    currentVoiceDurationSec: Int = 0,
    onSaveNote: (String, String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var noteText by remember { mutableStateOf(currentNote) }
    var noteMusic by remember { mutableStateOf(currentMusic) }
    var voiceAuraDurationSec by remember { mutableStateOf(currentVoiceDurationSec) }
    var isRecordingVoiceAura by remember { mutableStateOf(false) }
    var showFullMusicPicker by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(isRecordingVoiceAura) {
        if (isRecordingVoiceAura) {
            voiceAuraDurationSec = 1
            while (isRecordingVoiceAura && voiceAuraDurationSec < 15) {
                kotlinx.coroutines.delay(1000)
                voiceAuraDurationSec += 1
            }
            isRecordingVoiceAura = false
        }
    }

    val playingTrackId by com.example.ui.components.RealMusicSynthesizer.playingTrackId.collectAsState()
    val isPlaying by com.example.ui.components.RealMusicSynthesizer.isPlaying.collectAsState()

    DisposableEffect(Unit) {
        onDispose {
            VibeoPlaybackCoordinator.releaseOwner("note_composer")
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            VibeoPlaybackCoordinator.releaseOwner("note_composer")
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 26.dp)
                .testTag("note_composer_modal"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Share a Note & 15s Voice Aura 🎙️",
                        style = MaterialTheme.typography.headlineSmall,
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Visible for 24h at the top of Chats, Search & Your Profile",
                        fontSize = 11.sp,
                        color = glass.secondaryTextColor
                    )
                }
                IconButton(
                    onClick = {
                        VibeoPlaybackCoordinator.releaseOwner("note_composer")
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = glass.primaryTextColor)
                }
            }

            // Live Instagram Note Bubble Preview + Animated Voice Aura Waveform
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassPanel(cornerRadius = 20.dp, extraAlpha = 0.12f)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = noteText.ifBlank { "What's on your mind?" },
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    if (voiceAuraDurationSec > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                .border(1.dp, Color(0xFF10B981), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "🎙️ ılılılılılı (${voiceAuraDurationSec}s Voice Aura + Lo-Fi Beat)",
                                color = Color(0xFF10B981),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (noteMusic.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val resolvedTrack = com.example.ui.components.VibeoMusicCatalog.resolveTrackByTag(noteMusic)
                        val isPreviewPlaying = isPlaying && playingTrackId == resolvedTrack.id
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPreviewPlaying) CloseFriendsGreen else glass.surfaceColor)
                                .border(1.dp, glass.accentColor, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isPreviewPlaying && VibeoPlaybackCoordinator.isOwner("note_composer")) {
                                        VibeoPlaybackCoordinator.releaseOwner("note_composer")
                                    } else {
                                        VibeoPlaybackCoordinator.claimOwner("note_composer")
                                        com.example.ui.components.RealMusicSynthesizer.playTrack(resolvedTrack)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (isPreviewPlaying) "🔊 Playing: $noteMusic" else "🎵 $noteMusic (Tap to Play)",
                                color = if (isPreviewPlaying) Color.Black else glass.accentColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { if (it.length <= 60) noteText = it },
                label = { Text("Share a thought (${noteText.length}/60)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_text_input")
            )

            // 15-Second "Voice Aura" Recorder Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(glass.surfaceColor)
                    .border(1.dp, if (isRecordingVoiceAura) HeartRed else Color(0xFF10B981).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRecordingVoiceAura) "🔴 Recording Voice Aura... ${voiceAuraDurationSec}/15s" else "🎙️ 15-Second Voice Aura Note",
                        color = if (isRecordingVoiceAura) HeartRed else glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "Record your voice or shayari with a soft Lo-Fi background beat",
                        color = glass.secondaryTextColor,
                        fontSize = 10.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (voiceAuraDurationSec > 0 && !isRecordingVoiceAura) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(HeartRed.copy(alpha = 0.2f))
                                .clickable { voiceAuraDurationSec = 0 }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("Clear", color = HeartRed, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isRecordingVoiceAura) HeartRed else Color(0xFF10B981))
                            .clickable {
                                isRecordingVoiceAura = !isRecordingVoiceAura
                                if (!isRecordingVoiceAura && voiceAuraDurationSec == 0) {
                                    voiceAuraDurationSec = 15
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("record_voice_aura_button")
                    ) {
                        Text(
                            text = if (isRecordingVoiceAura) "Stop" else if (voiceAuraDurationSec > 0) "15s Ready ✓" else "Record 15s",
                            color = if (isRecordingVoiceAura) Color.White else Color.Black,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Instagram-Style "Add Song from All Songs Library" Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { showFullMusicPicker = true },
                    colors = ButtonDefaults.buttonColors(containerColor = glass.surfaceColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.dp, glass.accentColor, RoundedCornerShape(14.dp))
                        .testTag("open_note_music_picker_button")
                ) {
                    Text(
                        text = if (noteMusic.isBlank()) "🎵 Add Song from All Songs Library" else "🎵 Change Song & Trim Clip",
                        color = glass.primaryTextColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }

                if (noteMusic.isNotBlank()) {
                    IconButton(
                        onClick = {
                            VibeoPlaybackCoordinator.releaseOwner("note_composer")
                            noteMusic = ""
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(glass.surfaceColor)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove Song", tint = HeartRed)
                    }
                }
            }

            // Quick Trending Song Chips for Instant 1-Tap Note Music
            Text(
                text = "Quick Trending Songs (Tap to attach & hear):",
                fontSize = 11.sp,
                color = glass.secondaryTextColor,
                fontWeight = FontWeight.SemiBold
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(com.example.ui.components.VibeoMusicCatalog.allSongs.take(8), key = { it.id }) { song ->
                    val tag = song.formatAudioTag()
                    val isSelected = noteMusic.contains(song.title, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) glass.accentColor else glass.surfaceColor)
                            .border(1.dp, glass.borderColor, RoundedCornerShape(12.dp))
                            .clickable {
                                noteMusic = tag
                                VibeoPlaybackCoordinator.claimOwner("note_composer")
                                com.example.ui.components.RealMusicSynthesizer.playTrack(song, song.defaultClipStartSec)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "🎵 ${song.title} • ${song.artist}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) glass.onAccentColor else glass.primaryTextColor
                        )
                    }
                }
            }

            Button(
                onClick = {
                    VibeoPlaybackCoordinator.releaseOwner("note_composer")
                    onSaveNote(noteText, noteMusic, voiceAuraDurationSec)
                },
                colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("share_note_submit_button")
            ) {
                Text("Share Note & Voice Aura Live", color = glass.backgroundColor, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }

    if (showFullMusicPicker) {
        com.example.ui.components.InstagramMusicPickerSheet(
            currentAudioTag = noteMusic,
            targetContextLabel = "Your Note",
            onSelectSongWithClip = { formattedTag, _, _, _ ->
                noteMusic = formattedTag
                showFullMusicPicker = false
            },
            onDismiss = { showFullMusicPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowersFollowingModalSheet(
    title: String,
    accounts: List<UserProfile> = emptyList(),
    isFollowingUser: (String) -> Boolean = { false },
    onToggleFollowUser: (String) -> Unit = {},
    onOpenPeerByUsername: (String) -> Unit = {},
    onMessageUser: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val glass = com.example.ui.theme.LocalLiquidGlass.current
    var searchQuery by remember { mutableStateOf("") }
    val filteredAccounts = remember(accounts, searchQuery) {
        val q = searchQuery.trim().removePrefix("@")
        if (q.isBlank()) accounts
        else accounts.filter {
            it.username.contains(q, ignoreCase = true) || it.fullName.contains(q, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.elevatedSurfaceColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$title (${accounts.size})",
                style = MaterialTheme.typography.headlineSmall,
                color = glass.primaryTextColor,
                fontWeight = FontWeight.ExtraBold
            )

            if (accounts.isNotEmpty()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search @$title...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filteredAccounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(glass.surfaceColor)
                        .border(1.dp, glass.borderColor, RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (accounts.isEmpty()) {
                                if (title.equals("Followers", ignoreCase = true)) "0 Followers Yet" else "Following 0 Accounts"
                            } else {
                                "No matching accounts for \"$searchQuery\""
                            },
                            color = glass.primaryTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (title.equals("Followers", ignoreCase = true)) {
                                "When other @username IDs follow your account on Vibeo Max, they'll appear here in real time."
                            } else {
                                "Accounts you follow on Vibeo Max will appear here."
                            },
                            color = glass.secondaryTextColor,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(filteredAccounts.distinctBy { it.username.lowercase() }, key = { it.username.lowercase() }) { acc ->
                        val followingThis = isFollowingUser(acc.username)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .liquidGlassPanel(cornerRadius = 16.dp)
                                .clickable {
                                    onDismiss()
                                    onOpenPeerByUsername(acc.username)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                AsyncImage(
                                    model = acc.avatarUrl,
                                    contentDescription = acc.username,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text("@${acc.username}", color = glass.primaryTextColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(acc.fullName, color = glass.secondaryTextColor, fontSize = 11.sp)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onToggleFollowUser(acc.username) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (followingThis) glass.surfaceColor else VerifiedBlue
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = if (followingThis) "Following ✓" else "Follow",
                                        color = if (followingThis) glass.primaryTextColor else Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onMessageUser(acc.username)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = glass.primaryTextColor),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text("Message", color = glass.backgroundColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

