package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.HeartRed
import com.example.ui.theme.InstagramStoryGradient
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.PacificoFontFamily
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.iosSpringClickable
import com.example.ui.viewmodel.HomeFeedFilter
import com.example.ui.viewmodel.VibeoTab

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import com.example.R
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VibeoTopHeaderBar(
    visible: Boolean,
    currentFilter: HomeFeedFilter,
    hasUnreadNotifications: Boolean,
    unreadDmCount: Int,
    onSelectFilter: (HomeFeedFilter) -> Unit,
    onOpenSettingsAndTheme: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenDms: () -> Unit,
    onToggleGhostFocusMode: () -> Unit = {},
    onLongPressSecretSpace: () -> Unit = {},
    onToggleDiwaliTheme: () -> Unit = {}
) {
    val glass = LocalLiquidGlass.current
    var dropdownExpanded by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(animationSpec = glass.scaledTween(), initialOffsetY = { -it }) + fadeIn(glass.scaledTween()),
        exit = slideOutVertically(animationSpec = glass.scaledTween(), targetOffsetY = { -it }) + fadeOut(glass.scaledTween())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (glass.diwaliFestiveMode) {
                            listOf(
                                Color(0xFF23080E).copy(alpha = 0.97f),
                                glass.backgroundColor.copy(alpha = 0.93f)
                            )
                        } else {
                            listOf(
                                glass.backgroundColor.copy(alpha = 0.96f),
                                glass.backgroundColor.copy(alpha = 0.90f)
                            )
                        }
                    )
                )
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Balanced Brand Wordmark (Long-press opens Disappearing Secret Space) + Feed Filter Selector
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = { dropdownExpanded = true },
                                onLongClick = { onLongPressSecretSpace() }
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("brand_header_dropdown")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vibeo_max_logo),
                            contentDescription = "Vibeo Max Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (glass.diwaliFestiveMode) {
                            Text(
                                text = "🪔 ",
                                fontSize = 18.sp
                            )
                        }
                        Text(
                            text = "Vibeo Max",
                            fontFamily = com.example.ui.theme.MontserratFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            letterSpacing = (-0.4).sp,
                            maxLines = 1,
                            color = if (glass.diwaliFestiveMode) Color(0xFFFDE68A) else glass.primaryTextColor
                        )
                        if (currentFilter != HomeFeedFilter.FOR_YOU) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(glass.accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = currentFilter.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch Feed Mode",
                            tint = glass.primaryTextColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                        modifier = Modifier
                            .background(glass.elevatedSurfaceColor)
                            .border(0.8.dp, glass.borderColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bolt, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            "For You ✨",
                                            color = glass.primaryTextColor,
                                            fontWeight = if (currentFilter == HomeFeedFilter.FOR_YOU) FontWeight.ExtraBold else FontWeight.SemiBold
                                        )
                                        Text(
                                            "AI Personalized to your taste",
                                            color = glass.accentColor,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectFilter(HomeFeedFilter.FOR_YOU)
                            },
                            modifier = Modifier.testTag("feed_filter_for_you")
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Home, contentDescription = null, tint = glass.primaryTextColor, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("All Feed", color = glass.primaryTextColor, fontWeight = if (currentFilter == HomeFeedFilter.ALL) FontWeight.ExtraBold else FontWeight.Normal)
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectFilter(HomeFeedFilter.ALL)
                            },
                            modifier = Modifier.testTag("feed_filter_all")
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Fresh Spotlight 🚀", color = glass.primaryTextColor, fontWeight = if (currentFilter == HomeFeedFilter.SPOTLIGHT) FontWeight.ExtraBold else FontWeight.SemiBold)
                                        Text("Zero-Follower Booster (500-1K Reach)", color = Color(0xFF10B981), fontSize = 9.sp)
                                    }
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectFilter(HomeFeedFilter.SPOTLIGHT)
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.People, contentDescription = null, tint = glass.accentColor, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Following", color = glass.primaryTextColor, fontWeight = if (currentFilter == HomeFeedFilter.FOLLOWING) FontWeight.ExtraBold else FontWeight.Normal)
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectFilter(HomeFeedFilter.FOLLOWING)
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Favorites", color = glass.primaryTextColor, fontWeight = if (currentFilter == HomeFeedFilter.FAVORITES) FontWeight.ExtraBold else FontWeight.Normal)
                                }
                            },
                            onClick = {
                                dropdownExpanded = false
                                onSelectFilter(HomeFeedFilter.FAVORITES)
                            }
                        )
                    }
                }

                // Right Side: Ghost/Focus Mode, Notifications, DMs, Quick Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // 1-Tap Ghost / Pure Focus Mode Toggle
                    IconButton(
                        onClick = onToggleGhostFocusMode,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("header_ghost_focus_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (glass.ghostFocusMode) Color(0xFF10B981).copy(alpha = 0.22f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (glass.ghostFocusMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle Ghost / Pure Focus Mode",
                                tint = if (glass.ghostFocusMode) Color(0xFF10B981) else glass.primaryTextColor.copy(alpha = 0.8f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("header_notifications_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasUnreadNotifications) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Notifications Activity",
                                tint = if (hasUnreadNotifications) HeartRed else glass.primaryTextColor,
                                modifier = Modifier.size(23.dp)
                            )
                            if (hasUnreadNotifications) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                        .clip(CircleShape)
                                        .background(HeartRed)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenDms,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("header_dm_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Direct Messages",
                                tint = glass.primaryTextColor,
                                modifier = Modifier.size(21.dp)
                            )
                            if (unreadDmCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-4).dp)
                                        .clip(CircleShape)
                                        .background(HeartRed)
                                        .padding(horizontal = 4.5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadDmCount.toString(),
                                        fontFamily = RobotoMonoFontFamily,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onOpenSettingsAndTheme,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("header_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Settings & Liquid Glass Studio",
                            tint = if (glass.diwaliFestiveMode) Color(0xFFFBBF24) else glass.primaryTextColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Status Row (Only renders if Ghost Focus, Data Saver, or Legacy Test Mode is active)
            if (glass.diwaliFestiveMode || glass.ghostFocusMode || glass.dataSaverMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(androidx.compose.foundation.rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (glass.diwaliFestiveMode) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.surfaceColor)
                                .border(0.8.dp, glass.borderColor, RoundedCornerShape(10.dp))
                                .iosSpringClickable { onToggleDiwaliTheme() }
                                .padding(horizontal = 10.dp, vertical = 3.5.dp)
                                .testTag("header_diwali_theme_toggle")
                        ) {
                            Text(
                                text = "Switch to Balanced Default Theme",
                                color = glass.secondaryTextColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (glass.ghostFocusMode) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                .border(0.8.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .iosSpringClickable { onToggleGhostFocusMode() }
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "👻 Ghost Focus Mode • Close Friends Only & Metrics Hidden",
                                color = Color(0xFF10B981),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    if (glass.dataSaverMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.accentColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = glass.accentColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "480p Saver (<100MB/hr) • ${String.format(java.util.Locale.US, "%.1f", glass.dataSavedMb)} MB Saved",
                                color = glass.accentColor,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Subtle Hairline Glass / Diwali Gold Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (glass.diwaliFestiveMode) 1.dp else 0.5.dp)
                    .background(
                        if (glass.diwaliFestiveMode) {
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFFFBBF24).copy(alpha = 0.55f),
                                    Color(0xFFF97316).copy(alpha = 0.65f),
                                    Color(0xFFFBBF24).copy(alpha = 0.55f),
                                    Color.Transparent
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.7f else 0.14f),
                                    glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.7f else 0.14f)
                                )
                            )
                        }
                    )
            )
        }
    }
}

@Composable
fun VibeoBottomNavigationBar(
    selectedTab: VibeoTab,
    userAvatarUrl: String,
    hasActiveStory: Boolean,
    onSelectTab: (VibeoTab) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val isMaxGlass = glass.performanceMode == com.example.ui.theme.UiPerformanceMode.MAX
    val isLite = glass.performanceMode == com.example.ui.theme.UiPerformanceMode.LITE
    val tabsOrder = remember {
        listOf(
            VibeoTab.HOME,
            VibeoTab.EXPLORE,
            VibeoTab.CREATE,
            VibeoTab.REELS,
            VibeoTab.PROFILE
        )
    }
    val selectedIndex = tabsOrder.indexOf(selectedTab).coerceAtLeast(0)

    // Interactive Horizontal Drag-Slider State for Bottom Navigation Bar
    // Updates sliderDragFraction + dragPreviewIndex visually mid-drag, and commits onSelectTab ONCE on drag end.
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPreviewIndex by remember { mutableIntStateOf(selectedIndex) }
    var sliderDragFraction by remember {
        mutableFloatStateOf((selectedIndex / 4f).coerceIn(0f, 1f))
    }
    LaunchedEffect(selectedIndex) {
        if (!isDraggingSlider) {
            dragPreviewIndex = selectedIndex
            sliderDragFraction = (selectedIndex / 4f).coerceIn(0f, 1f)
        }
    }

    if (isLite) {
        // LITE (Low-Device Max FPS):
        // Clean, full-width flat bottom bar with zero-animation instant tab switching
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.backgroundColor)
                .navigationBarsPadding()
                .testTag("floating_bottom_nav_slider")
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val slotWidthPx = totalWidthPx / 5f
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(tabsOrder, totalWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDraggingSlider = true
                                val x = offset.x.coerceIn(0f, totalWidthPx - 1f)
                                dragPreviewIndex = (x / slotWidthPx).toInt().coerceIn(0, 4)
                                sliderDragFraction = (dragPreviewIndex / 4f).coerceIn(0f, 1f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val x = change.position.x.coerceIn(0f, totalWidthPx - 1f)
                                val nextIdx = (x / slotWidthPx).toInt().coerceIn(0, 4)
                                if (nextIdx != dragPreviewIndex) {
                                    try {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    } catch (_: Exception) {}
                                }
                                dragPreviewIndex = nextIdx
                                sliderDragFraction = ((x - slotWidthPx / 2f) / (totalWidthPx - slotWidthPx)).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                isDraggingSlider = false
                                onSelectTab(tabsOrder[dragPreviewIndex])
                            },
                            onDragCancel = {
                                isDraggingSlider = false
                                dragPreviewIndex = selectedIndex
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            if (glass.diwaliFestiveMode) Color(0xFFFBBF24).copy(alpha = 0.45f)
                            else glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.75f else 0.16f)
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavIconItem(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == VibeoTab.HOME,
                        activeIcon = Icons.Filled.Home,
                        inactiveIcon = Icons.Outlined.Home,
                        label = "Home",
                        tag = "nav_home",
                        isLite = true,
                        onClick = { onSelectTab(VibeoTab.HOME) }
                    )
                    BottomNavIconItem(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == VibeoTab.EXPLORE,
                        activeIcon = Icons.Filled.Search,
                        inactiveIcon = Icons.Outlined.Search,
                        label = "Search",
                        tag = "nav_explore",
                        isLite = true,
                        onClick = { onSelectTab(VibeoTab.EXPLORE) }
                    )
                    BottomNavIconItem(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == VibeoTab.CREATE,
                        activeIcon = Icons.Filled.AddBox,
                        inactiveIcon = Icons.Outlined.AddBox,
                        label = "Create",
                        tag = "nav_create",
                        isLite = true,
                        onClick = { onSelectTab(VibeoTab.CREATE) }
                    )
                    BottomNavIconItem(
                        modifier = Modifier.weight(1f),
                        selected = selectedTab == VibeoTab.REELS,
                        activeIcon = Icons.Filled.VideoLibrary,
                        inactiveIcon = Icons.Outlined.VideoLibrary,
                        label = "Reels",
                        tag = "nav_reels",
                        isLite = true,
                        onClick = { onSelectTab(VibeoTab.REELS) }
                    )
                    val profileSelected = selectedTab == VibeoTab.PROFILE
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                try {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                } catch (_: Exception) {}
                                onSelectTab(VibeoTab.PROFILE)
                            }
                            .testTag("nav_profile")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (profileSelected || hasActiveStory) 1.8.dp else 1.dp,
                                    brush = if (profileSelected || hasActiveStory) {
                                        InstagramStoryGradient
                                    } else {
                                        Brush.linearGradient(
                                            listOf(
                                                glass.primaryTextColor.copy(alpha = 0.45f),
                                                glass.primaryTextColor.copy(alpha = 0.18f)
                                            )
                                        )
                                    },
                                    shape = CircleShape
                                )
                                .padding(1.8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = userAvatarUrl,
                                contentDescription = "User Profile Tab",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // BALANCED (Minimal Clean Floating Pill Dock — crisp surface, ultra-smooth spring motion)
    // MAX (Floating Liquid Glass Pro Interactive Slider Dock — Tap OR Slide Across Tabs!)
    val useCleanMinimalSurface = !isMaxGlass
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 10.dp)
            .height(58.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(29.dp))
                .then(
                    if (useCleanMinimalSurface) {
                        Modifier
                            .background(glass.elevatedSurfaceColor.copy(alpha = 0.96f))
                            .border(
                                width = 0.75.dp,
                                color = glass.borderColor.copy(alpha = if (glass.activePreset.isLight) 0.75f else 0.42f),
                                shape = RoundedCornerShape(29.dp)
                            )
                    } else {
                        Modifier
                            .background(
                                if (glass.activePreset.isLight) {
                                    Brush.linearGradient(
                                        colors = listOf(
                                            glass.surfaceColor.copy(alpha = 0.96f),
                                            glass.cardColor.copy(alpha = 0.88f),
                                            glass.surfaceColor.copy(alpha = 0.94f)
                                        )
                                    )
                                } else {
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.14f),
                                            glass.accentColor.copy(alpha = 0.08f),
                                            glass.elevatedSurfaceColor.copy(alpha = 0.80f),
                                            glass.backgroundColor.copy(alpha = 0.88f)
                                        )
                                    )
                                }
                            )
                            .border(
                                width = if (isDraggingSlider) 1.05.dp else 0.75.dp,
                                brush = if (glass.activePreset.isLight) {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White,
                                            glass.accentColor.copy(alpha = 0.25f),
                                            glass.borderColor
                                        )
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.44f),
                                            glass.accentColor.copy(alpha = 0.24f),
                                            Color.White.copy(alpha = 0.10f)
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(29.dp)
                            )
                    }
                )
                .padding(horizontal = 6.dp, vertical = 5.dp)
                .testTag("floating_bottom_nav_slider")
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val slotWidthPx = totalWidthPx / 5f
            val slotWidth = maxWidth / 5f

            val targetLensOffsetDp = if (isDraggingSlider) {
                (maxWidth - slotWidth) * sliderDragFraction
            } else {
                slotWidth * selectedIndex
            }

            val animatedLensOffset by animateDpAsState(
                targetValue = targetLensOffsetDp,
                animationSpec = if (isDraggingSlider) {
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessHigh
                    )
                } else {
                    glass.scaledSpring()
                },
                label = "bottom_nav_slider_offset"
            )

            val lensScaleX by animateFloatAsState(
                targetValue = if (isDraggingSlider) 1.08f else 1.0f,
                animationSpec = glass.scaledSpring(),
                label = "slider_lens_scale_x"
            )
            val lensScaleY by animateFloatAsState(
                targetValue = if (isDraggingSlider) 0.94f else 1.0f,
                animationSpec = glass.scaledSpring(),
                label = "slider_lens_scale_y"
            )

            // Active Tab Indicator Pill Behind Active/Dragged Tab (Ultra-smooth spring glide in both BALANCED and MAX)
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedLensOffset.roundToPx(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 4.dp)
                    .graphicsLayer {
                        scaleX = lensScaleX
                        scaleY = lensScaleY
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .then(
                        if (useCleanMinimalSurface) {
                            Modifier
                                .background(
                                    glass.accentColor.copy(alpha = if (glass.activePreset.isLight) 0.13f else 0.17f)
                                )
                                .border(
                                    width = 0.85.dp,
                                    color = glass.accentColor.copy(alpha = if (glass.activePreset.isLight) 0.42f else 0.48f),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        } else {
                            Modifier
                                .background(
                                    if (glass.activePreset.isLight) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                glass.accentColor.copy(alpha = 0.18f),
                                                glass.accentColor.copy(alpha = 0.12f),
                                                glass.surfaceColor.copy(alpha = 0.92f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.22f),
                                                glass.accentColor.copy(alpha = 0.20f),
                                                Color.White.copy(alpha = 0.08f)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = if (isDraggingSlider) 1.05.dp else 0.75.dp,
                                    brush = if (glass.activePreset.isLight) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                glass.accentColor.copy(alpha = 0.55f),
                                                glass.accentColor.copy(alpha = 0.30f),
                                                glass.borderColor
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.White.copy(alpha = 0.52f),
                                                glass.accentColor.copy(alpha = 0.34f),
                                                Color.White.copy(alpha = 0.12f)
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(24.dp)
                                )
                        }
                    )
            )

            // Subtle Slider Handle Indicator Pill at Top Center of Dock (MAX Liquid Glass only)
            if (!useCleanMinimalSurface) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(26.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(
                            if (glass.diwaliFestiveMode) Color(0xFFFBBF24).copy(alpha = 0.55f)
                            else glass.primaryTextColor.copy(alpha = 0.20f)
                        )
                )
            }

            // 5 Harmonious Dock Items — Supports Both Direct Tap AND Horizontal Drag Sliding with Haptic Ticks
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(tabsOrder, totalWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDraggingSlider = true
                                val x = offset.x.coerceIn(0f, totalWidthPx - 1f)
                                dragPreviewIndex = (x / slotWidthPx).toInt().coerceIn(0, 4)
                                sliderDragFraction = ((x - slotWidthPx / 2f) / (totalWidthPx - slotWidthPx)).coerceIn(0f, 1f)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val x = change.position.x.coerceIn(0f, totalWidthPx - 1f)
                                val nextIdx = (x / slotWidthPx).toInt().coerceIn(0, 4)
                                if (nextIdx != dragPreviewIndex) {
                                    try {
                                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    } catch (_: Exception) {}
                                }
                                dragPreviewIndex = nextIdx
                                sliderDragFraction = ((x - slotWidthPx / 2f) / (totalWidthPx - slotWidthPx)).coerceIn(0f, 1f)
                            },
                            onDragEnd = {
                                isDraggingSlider = false
                                onSelectTab(tabsOrder[dragPreviewIndex])
                            },
                            onDragCancel = {
                                isDraggingSlider = false
                                dragPreviewIndex = selectedIndex
                            }
                        )
                    },
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavIconItem(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == VibeoTab.HOME,
                    activeIcon = Icons.Filled.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    label = "Home",
                    tag = "nav_home",
                    isLite = false,
                    onClick = { onSelectTab(VibeoTab.HOME) }
                )

                BottomNavIconItem(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == VibeoTab.EXPLORE,
                    activeIcon = Icons.Filled.Search,
                    inactiveIcon = Icons.Outlined.Search,
                    label = "Search",
                    tag = "nav_explore",
                    isLite = false,
                    onClick = { onSelectTab(VibeoTab.EXPLORE) }
                )

                BottomNavIconItem(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == VibeoTab.CREATE,
                    activeIcon = Icons.Filled.AddBox,
                    inactiveIcon = Icons.Outlined.AddBox,
                    label = "Create",
                    tag = "nav_create",
                    isLite = false,
                    onClick = { onSelectTab(VibeoTab.CREATE) }
                )

                BottomNavIconItem(
                    modifier = Modifier.weight(1f),
                    selected = selectedTab == VibeoTab.REELS,
                    activeIcon = Icons.Filled.VideoLibrary,
                    inactiveIcon = Icons.Outlined.VideoLibrary,
                    label = "Reels",
                    tag = "nav_reels",
                    isLite = false,
                    onClick = { onSelectTab(VibeoTab.REELS) }
                )

                val profileSelected = selectedTab == VibeoTab.PROFILE
                val profileInteraction = remember { MutableInteractionSource() }
                val isProfilePressed by profileInteraction.collectIsPressedAsState()
                val profileScale by animateFloatAsState(
                    targetValue = when {
                        isProfilePressed -> 0.88f
                        profileSelected -> 1.10f
                        else -> 1.0f
                    },
                    animationSpec = glass.scaledSpring(),
                    label = "profile_nav_scale"
                )
                val profileAlpha by animateFloatAsState(
                    targetValue = if (profileSelected) 1.0f else 0.72f,
                    animationSpec = glass.scaledTween(180),
                    label = "profile_nav_alpha"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = profileInteraction,
                            indication = null
                        ) {
                            try {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            } catch (_: Exception) {}
                            onSelectTab(VibeoTab.PROFILE)
                        }
                        .testTag("nav_profile")
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer {
                                scaleX = profileScale
                                scaleY = profileScale
                                alpha = profileAlpha
                            }
                            .clip(CircleShape)
                            .border(
                                width = if (profileSelected || hasActiveStory) 1.6.dp else 1.dp,
                                brush = if (profileSelected || hasActiveStory) {
                                    InstagramStoryGradient
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            glass.primaryTextColor.copy(alpha = 0.45f),
                                            glass.primaryTextColor.copy(alpha = 0.18f)
                                        )
                                    )
                                },
                                shape = CircleShape
                            )
                            .padding(1.8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = userAvatarUrl,
                            contentDescription = "User Profile Tab",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomNavIconItem(
    modifier: Modifier = Modifier,
    selected: Boolean,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    isLite: Boolean = false,
    onClick: () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val iconScale = if (isLite) {
        1.0f
    } else {
        val animScale by animateFloatAsState(
            targetValue = when {
                isPressed -> 0.88f
                selected -> 1.12f
                else -> 1.0f
            },
            animationSpec = glass.scaledSpring(),
            label = "nav_icon_scale_$label"
        )
        animScale
    }
    val iconAlpha = if (isLite) {
        if (selected) 1.0f else 0.65f
    } else {
        val animAlpha by animateFloatAsState(
            targetValue = if (selected) 1.0f else 0.65f,
            animationSpec = glass.scaledTween(170),
            label = "nav_icon_alpha_$label"
        )
        animAlpha
    }
    val iconTint by animateColorAsState(
        targetValue = if (selected) glass.primaryTextColor else glass.secondaryTextColor,
        animationSpec = glass.scaledTween(170),
        label = "nav_icon_tint_$label"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    try {
                        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    } catch (_: Exception) {}
                    onClick()
                }
            )
            .testTag(tag)
    ) {
        Icon(
            imageVector = if (selected) activeIcon else inactiveIcon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier
                .size(23.5.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    alpha = iconAlpha
                }
        )
    }
}
