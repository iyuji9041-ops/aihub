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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VideocamOff
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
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

private val FrostBlue = Color(0xFF9DD2FF)
private val VaultGreen = Color(0xFF75F98A)

/**
 * Floating pill navigation dock supporting both Vertical Right (edge overlay) and
 * Horizontal Bottom (Scaffold bottomBar) orientations, with a 1-icon Media Guard
 * pop-out for per-site Audio & Video blocking.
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
    modifier: Modifier = Modifier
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
            onToggleMediaMenu = { mediaMenuOpen = !mediaMenuOpen },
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
            .padding(end = 10.dp, bottom = 14.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        if (isCollapsed) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .width(26.dp)
                    .height(64.dp)
                    .frostedBorder(RoundedCornerShape(20.dp))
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
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Side pop-out pill for Audio & Video blocking (positioned beside Media Guard icon)
                AnimatedVisibility(
                    visible = mediaMenuOpen,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f),
                    exit = fadeOut() + scaleOut(targetScale = 0.88f)
                ) {
                    MediaGuardPopout(
                        isAudioAllowed = isAudioAllowed,
                        isVideoAllowed = isVideoAllowed,
                        onToggleAudio = onToggleAudio,
                        onToggleVideo = onToggleVideo,
                        modifier = Modifier.padding(bottom = 52.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .frostedBorder(CircleShape)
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
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 1. Add (+) button
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Add AI",
                            containerColor = scheme.primary.copy(alpha = 0.16f),
                            iconTint = scheme.primary,
                            onClick = onAdd
                        )

                        // 2. Search (🔍)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Search AI",
                            containerColor = Color.Transparent,
                            iconTint = scheme.onSurfaceVariant,
                            onClick = onSearch
                        )

                        // Subtle divider
                        Box(
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .width(24.dp)
                                .height(1.dp)
                                .background(scheme.outlineVariant.copy(alpha = 0.5f))
                        )

                        // 3. Home (🏠)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.Home,
                            contentDescription = "Home",
                            containerColor = if (selected == DockTab.HOME) scheme.surfaceContainerHighest else Color.Transparent,
                            iconTint = if (selected == DockTab.HOME) scheme.onSurface else scheme.onSurfaceVariant,
                            onClick = onHome
                        )

                        // 4. Freeze (❄)
                        VerticalDockCircleButton(
                            icon = Icons.Rounded.AcUnit,
                            contentDescription = if (isFrozen) "Frozen" else "Freeze",
                            containerColor = if (isFrozen) FrostBlue.copy(alpha = 0.14f) else Color.Transparent,
                            iconTint = if (isFrozen) FrostBlue else FrostBlue.copy(alpha = 0.85f),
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

                        // 6. Media Guard (1 icon + side pop-out for Audio & Video)
                        VerticalDockCircleButton(
                            icon = mediaGuardIcon(isAudioAllowed, isVideoAllowed),
                            contentDescription = "Audio & Video Blocker",
                            containerColor = if (mediaMenuOpen || isAudioAllowed || isVideoAllowed) {
                                scheme.primary.copy(alpha = 0.16f)
                            } else {
                                Color.Transparent
                            },
                            iconTint = if (isAudioAllowed || isVideoAllowed) scheme.primary else scheme.onSurfaceVariant,
                            onClick = onToggleMediaMenu
                        )

                        // 7. Tools / Grid (⊞) — tap opens ToolsSheet, long-press opens Active Tabs
                        Surface(
                            shape = CircleShape,
                            color = scheme.primary,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .combinedClickable(onClick = onMore, onLongClick = onTabs)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                BadgedBox(
                                    badge = {
                                        if (tabCount > 0 && selected == DockTab.TABS) {
                                            Badge(
                                                containerColor = scheme.surface,
                                                contentColor = scheme.primary
                                            ) {
                                                Text(tabCount.toString(), fontSize = 8.sp)
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = "Tools & Tabs",
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(21.dp)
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
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                shadowElevation = 3.dp,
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
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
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
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .frostedBorder(CircleShape)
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
                            tint = if (isFrozen) FrostBlue else null,
                            onClick = onFreeze,
                            onLongClick = onFreezeLongPress
                        )
                        DockItem(
                            icon = Icons.Rounded.ElectricBolt,
                            label = "Vault",
                            selected = false,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onVault
                        )
                        DockItem(
                            icon = mediaGuardIcon(isAudioAllowed, isVideoAllowed),
                            label = "Media",
                            selected = mediaMenuOpen,
                            tint = if (isAudioAllowed || isVideoAllowed) MaterialTheme.colorScheme.primary else null,
                            onClick = onToggleMediaMenu
                        )
                        DockItem(
                            icon = Icons.Rounded.MoreHoriz,
                            label = "More",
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
        modifier = modifier.frostedBorder(CircleShape),
        shape = CircleShape,
        color = scheme.surfaceContainerHigh.copy(alpha = 0.98f),
        tonalElevation = 8.dp,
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
    val container = if (allowed) scheme.primaryContainer else scheme.surfaceContainerHighest
    val content = if (allowed) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    val border = if (allowed) scheme.primary.copy(alpha = 0.5f) else scheme.outlineVariant.copy(alpha = 0.35f)

    Surface(
        shape = CircleShape,
        color = container,
        border = BorderStroke(0.8.dp, border),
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
                modifier = Modifier.size(18.dp)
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
            .size(40.dp)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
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
        selected -> scheme.onPrimaryContainer
        tint != null -> tint
        else -> scheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) scheme.primaryContainer else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .animateContentSize(animationSpec = spring(stiffness = 600f))
            .padding(horizontal = if (selected) 14.dp else 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BadgedBox(
            badge = {
                if (badge != null) {
                    Badge(containerColor = scheme.primary, contentColor = scheme.onPrimary) {
                        Text(badge, fontSize = 9.sp)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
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
