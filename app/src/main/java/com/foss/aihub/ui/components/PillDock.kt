package com.foss.aihub.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Which dock item is highlighted. In a tab we highlight TABS ("you are inside a tab"). */
enum class DockTab { HOME, TABS }

enum class DockOrientation {
    VERTICAL,
    HORIZONTAL;

    companion object {
        fun fromSetting(value: String): DockOrientation =
            if (value.equals("horizontal", ignoreCase = true)) HORIZONTAL else VERTICAL
    }
}

private val FrostBlue = Color(0xFF7AB8F5)
private val VaultGreen = Color(0xFF7CC488)

/**
 * Floating pill navigation dock supporting both Vertical Right (edge overlay matching the
 * prototype capsule rail) and Horizontal Bottom (Scaffold bottomBar) orientations, with a
 * 1-icon Media Guard pop-out for per-site Audio & Video blocking and a floating search pill.
 */
@Composable
fun PillDock(
    orientation: DockOrientation,
    selected: DockTab,
    tabCount: Int,
    isFrozen: Boolean,
    isAudioAllowed: Boolean,
    isVideoAllowed: Boolean,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onSearch: () -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onFreeze: () -> Unit,
    onFreezeLongPress: () -> Unit,
    onVault: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleVideo: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    searchOpen: Boolean = false,
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onCloseSearch: () -> Unit = {}
) {
    var mediaMenuOpen by remember { mutableStateOf(false) }

    when (orientation) {
        DockOrientation.VERTICAL -> VerticalPillDock(
            selected = selected,
            tabCount = tabCount,
            isFrozen = isFrozen,
            isAudioAllowed = isAudioAllowed,
            isVideoAllowed = isVideoAllowed,
            mediaMenuOpen = mediaMenuOpen,
            onToggleMediaMenu = {
                if (!mediaMenuOpen && searchOpen) onCloseSearch()
                mediaMenuOpen = !mediaMenuOpen
            },
            searchOpen = searchOpen,
            searchQuery = searchQuery,
            onSearchQueryChange = onSearchQueryChange,
            onCloseSearch = onCloseSearch,
            collapsed = collapsed,
            onCollapsedChange = {
                if (it) mediaMenuOpen = false
                onCollapsedChange(it)
            },
            onAdd = { mediaMenuOpen = false; onAdd() },
            onSearch = { mediaMenuOpen = false; onSearch() },
            onHome = { mediaMenuOpen = false; onHome() },
            onTabs = { mediaMenuOpen = false; onTabs() },
            onFreeze = { mediaMenuOpen = false; onFreeze() },
            onFreezeLongPress = { mediaMenuOpen = false; onFreezeLongPress() },
            onVault = { mediaMenuOpen = false; onVault() },
            onToggleAudio = onToggleAudio,
            onToggleVideo = onToggleVideo,
            onMore = { mediaMenuOpen = false; onMore() },
            modifier = modifier
        )

        DockOrientation.HORIZONTAL -> HorizontalPillDock(
            selected = selected,
            tabCount = tabCount,
            isFrozen = isFrozen,
            isAudioAllowed = isAudioAllowed,
            isVideoAllowed = isVideoAllowed,
            mediaMenuOpen = mediaMenuOpen,
            onToggleMediaMenu = { mediaMenuOpen = !mediaMenuOpen },
            collapsed = collapsed,
            onCollapsedChange = {
                if (it) mediaMenuOpen = false
                onCollapsedChange(it)
            },
            onHome = { mediaMenuOpen = false; onHome() },
            onTabs = { mediaMenuOpen = false; onTabs() },
            onFreeze = { mediaMenuOpen = false; onFreeze() },
            onFreezeLongPress = { mediaMenuOpen = false; onFreezeLongPress() },
            onVault = { mediaMenuOpen = false; onVault() },
            onToggleAudio = onToggleAudio,
            onToggleVideo = onToggleVideo,
            onMore = { mediaMenuOpen = false; onMore() },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalPillDock(
    selected: DockTab,
    tabCount: Int,
    isFrozen: Boolean,
    isAudioAllowed: Boolean,
    isVideoAllowed: Boolean,
    mediaMenuOpen: Boolean,
    onToggleMediaMenu: () -> Unit,
    searchOpen: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onAdd: () -> Unit,
    onSearch: () -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onFreeze: () -> Unit,
    onFreezeLongPress: () -> Unit,
    onVault: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleVideo: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isCollapsed = collapsed && selected != DockTab.HOME

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(end = 11.dp, bottom = 14.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        if (isCollapsed) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, scheme.outlineVariant),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .width(26.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onCollapsedChange(false) }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total < -12f) onCollapsedChange(false) },
                            onHorizontalDrag = { _, dx -> total += dx }
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowLeft,
                        contentDescription = "Show dock",
                        modifier = Modifier.size(18.dp),
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Box(contentAlignment = Alignment.BottomEnd) {
                // Expandable Floating Horizontal Search Pill beside Search button (top=48.dp from rail top)
                AnimatedVisibility(
                    visible = searchOpen,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 58.dp)
                ) {
                    FloatingSearchPill(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onClose = onCloseSearch
                    )
                }

                // Side pop-out pill for Audio & Video blocking beside Media Guard button
                AnimatedVisibility(
                    visible = mediaMenuOpen,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 48.dp, end = 58.dp)
                ) {
                    MediaGuardPopout(
                        isAudioAllowed = isAudioAllowed,
                        isVideoAllowed = isVideoAllowed,
                        onToggleAudio = onToggleAudio,
                        onToggleVideo = onToggleVideo
                    )
                }

                // Vertical Floating Pill Rail (48.dp width matching prototype)
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .pointerInput(selected) {
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = {
                                    // Swipe right on dock to collapse into thin edge handle inside a tab
                                    if (total > 24f && selected != DockTab.HOME) onCollapsedChange(true)
                                },
                                onHorizontalDrag = { _, dx -> total += dx }
                            )
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // 1. Add Custom AI (+)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add Custom AI",
                            containerColor = scheme.primaryContainer,
                            iconTint = scheme.primary,
                            onClick = onAdd
                        )

                        // 2. Search (🔍)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search AI",
                            containerColor = if (searchOpen) scheme.primary else Color.Transparent,
                            iconTint = if (searchOpen) scheme.onPrimary else scheme.onSurface,
                            onClick = onSearch
                        )

                        // Subtle horizontal divider
                        Box(
                            modifier = Modifier
                                .padding(vertical = 1.dp)
                                .width(24.dp)
                                .height(1.dp)
                                .background(scheme.outlineVariant)
                        )

                        // 3. Home (🏠)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Home,
                            contentDescription = "Home",
                            containerColor = if (selected == DockTab.HOME) scheme.primary else Color.Transparent,
                            iconTint = if (selected == DockTab.HOME) scheme.onPrimary else scheme.onSurface,
                            onClick = onHome
                        )

                        // 4. Freeze (❄)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.AcUnit,
                            contentDescription = if (isFrozen) "Frozen" else "Freeze",
                            containerColor = if (isFrozen) Color(0xFF1B2B3A) else Color.Transparent,
                            iconTint = FrostBlue,
                            onClick = onFreeze,
                            onLongClick = onFreezeLongPress
                        )

                        // 5. Vault (⚡)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.ElectricBolt,
                            contentDescription = "Prompt Vault",
                            containerColor = Color.Transparent,
                            iconTint = VaultGreen,
                            onClick = onVault
                        )

                        // 6. Media Guard (1 icon + left pop-out for Audio & Video blocking)
                        VerticalDockCircleButton(
                            icon = mediaGuardIcon(isAudioAllowed, isVideoAllowed),
                            contentDescription = "Audio & Video Blocker",
                            containerColor = if (mediaMenuOpen || isAudioAllowed || isVideoAllowed) {
                                scheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                            iconTint = if (mediaMenuOpen || isAudioAllowed || isVideoAllowed) scheme.primary else scheme.onSurfaceVariant,
                            onClick = onToggleMediaMenu
                        )

                        // 7. Active Tabs Grid (⊞ with live count badge) — tap opens Active Tabs, long-press opens Tools
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected == DockTab.TABS) scheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(onClick = onTabs, onLongClick = onMore)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = "Active AI Tabs",
                                        tint = if (selected == DockTab.TABS) scheme.onPrimary else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            if (tabCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected == DockTab.TABS) scheme.surface else scheme.primary,
                                    border = BorderStroke(1.dp, scheme.outlineVariant),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 2.dp, y = (-2).dp)
                                ) {
                                    Text(
                                        text = tabCount.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected == DockTab.TABS) scheme.primary else scheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Surface(
        shape = CircleShape,
        color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 10.dp,
        modifier = Modifier
            .width(240.dp)
            .height(42.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = scheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search AI tools...",
                        fontSize = 12.5.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = scheme.onSurface,
                        fontSize = 12.5.sp
                    ),
                    cursorBrush = SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onClose() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun HorizontalPillDock(
    selected: DockTab,
    tabCount: Int,
    isFrozen: Boolean,
    isAudioAllowed: Boolean,
    isVideoAllowed: Boolean,
    mediaMenuOpen: Boolean,
    onToggleMediaMenu: () -> Unit,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onFreeze: () -> Unit,
    onFreezeLongPress: () -> Unit,
    onVault: () -> Unit,
    onToggleAudio: () -> Unit,
    onToggleVideo: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCollapsed = collapsed && selected != DockTab.HOME
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (isCollapsed) {
            Surface(
                shape = CircleShape,
                color = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .width(64.dp)
                    .height(22.dp)
                    .clip(CircleShape)
                    .clickable { onCollapsedChange(false) }
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total < -12f) onCollapsedChange(false) },
                            onVerticalDrag = { _, dy -> total += dy }
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Show dock",
                        modifier = Modifier.size(18.dp),
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = mediaMenuOpen,
                    enter = fadeIn() + scaleIn(initialScale = 0.9f),
                    exit = fadeOut() + scaleOut(targetScale = 0.9f)
                ) {
                    MediaGuardPopout(
                        isAudioAllowed = isAudioAllowed,
                        isVideoAllowed = isVideoAllowed,
                        onToggleAudio = onToggleAudio,
                        onToggleVideo = onToggleVideo
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .pointerInput(selected) {
                            var total = 0f
                            detectVerticalDragGestures(
                                onDragStart = { total = 0f },
                                onDragEnd = {
                                    if (total > 24f && selected != DockTab.HOME) onCollapsedChange(true)
                                },
                                onVerticalDrag = { _, dy -> total += dy }
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockItem(
                            icon = Icons.Rounded.Home,
                            label = "Home",
                            selected = selected == DockTab.HOME,
                            onClick = onHome
                        )
                        DockItem(
                            icon = Icons.Rounded.Layers,
                            label = "Tabs",
                            selected = selected == DockTab.TABS,
                            badge = if (tabCount > 0) tabCount.toString() else null,
                            onClick = onTabs
                        )
                        DockItem(
                            icon = Icons.Rounded.AcUnit,
                            label = if (isFrozen) "Frozen" else "Freeze",
                            selected = false,
                            tint = FrostBlue,
                            onClick = onFreeze,
                            onLongClick = onFreezeLongPress
                        )
                        DockItem(
                            icon = Icons.Rounded.ElectricBolt,
                            label = "Vault",
                            selected = false,
                            tint = VaultGreen,
                            onClick = onVault
                        )
                        DockItem(
                            icon = mediaGuardIcon(isAudioAllowed, isVideoAllowed),
                            label = "Media",
                            selected = mediaMenuOpen,
                            tint = if (isAudioAllowed || isVideoAllowed) scheme.primary else null,
                            onClick = onToggleMediaMenu
                        )
                        DockItem(
                            icon = Icons.Rounded.MoreHoriz,
                            label = "Tools",
                            selected = false,
                            onClick = onMore
                        )
                    }
                }
            }
        }
    }
}

private fun mediaGuardIcon(isAudioAllowed: Boolean, isVideoAllowed: Boolean): ImageVector = when {
    !isAudioAllowed && !isVideoAllowed -> Icons.Outlined.VolumeOff
    isAudioAllowed -> Icons.Outlined.VolumeUp
    else -> Icons.Outlined.Videocam
}

@Composable
private fun MediaGuardPopout(
    isAudioAllowed: Boolean,
    isVideoAllowed: Boolean,
    onToggleAudio: () -> Unit,
    onToggleVideo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = scheme.surfaceContainerHigh.copy(alpha = 0.98f),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaPopoutPill(
                icon = if (isAudioAllowed) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                label = if (isAudioAllowed) "Audio On" else "Audio Off",
                allowed = isAudioAllowed,
                onClick = onToggleAudio
            )
            MediaPopoutPill(
                icon = if (isVideoAllowed) Icons.Outlined.Videocam else Icons.Outlined.VideocamOff,
                label = if (isVideoAllowed) "Video On" else "Video Off",
                allowed = isVideoAllowed,
                onClick = onToggleVideo
            )
        }
    }
}

@Composable
private fun MediaPopoutPill(
    icon: ImageVector,
    label: String,
    allowed: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (allowed) scheme.primary else scheme.surfaceContainerHighest
    val content = if (allowed) scheme.onPrimary else scheme.onSurfaceVariant
    val border = if (allowed) scheme.primary else scheme.outline

    Surface(
        shape = CircleShape,
        color = container,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = content,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = content,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalDockCircleButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    badge: String? = null,
    onLongClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val contentColor = when {
        selected -> scheme.onPrimary
        tint != null -> tint
        else -> scheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) scheme.primary else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .animateContentSize(animationSpec = spring(stiffness = 600f))
            .padding(horizontal = if (selected) 14.dp else 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BadgedBox(
            badge = {
                if (badge != null) {
                    Badge(
                        containerColor = if (selected) scheme.surface else scheme.primary,
                        contentColor = if (selected) scheme.primary else scheme.onPrimary
                    ) {
                        Text(badge, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        if (selected) {
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
