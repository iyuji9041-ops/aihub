package com.foss.aihub.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

private val FrostBlue = Color(0xFF9DD2FF)

/**
 * Floating pill navigation dock.
 *
 * Design decisions:
 *  - Only the selected item shows its label (expanding pill) -> compact, but still readable.
 *  - Used as Scaffold.bottomBar, so the WebView is resized ABOVE the dock and never hides the
 *    chat input of the AI site (a pure overlay would cover it).
 *  - Swipe down on the dock collapses it to a thin handle (gets the vertical space back while
 *    chatting); tap / swipe up on the handle brings it back. Never collapsed on Home.
 */
@Composable
fun PillDock(
    selected: DockTab,
    tabCount: Int,
    isFrozen: Boolean,
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    onHome: () -> Unit,
    onTabs: () -> Unit,
    onFreeze: () -> Unit,
    onFreezeLongPress: () -> Unit,
    onVault: () -> Unit,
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
            // Thin handle that reserves only ~22dp of height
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
                                // swipe down = collapse (only inside a tab)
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
            // expanding-pill animation when an item becomes selected
            .animateContentSize(animationSpec = spring(stiffness = 600f))
            .padding(horizontal = if (selected) 16.dp else 13.dp, vertical = 10.dp),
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
                modifier = Modifier.size(24.dp)
            )
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
