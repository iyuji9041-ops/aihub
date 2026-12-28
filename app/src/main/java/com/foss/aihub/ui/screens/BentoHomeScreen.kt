package com.foss.aihub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foss.aihub.models.AiService
import com.foss.aihub.ui.components.TonalMonogramAvatar
import com.foss.aihub.ui.components.frostedBorder

private val ReadyActiveGreen = Color(0xFF7CC488)
private val FrozenBlue = Color(0xFF7AB8F5)
private val ActiveCardBg = Color(0xFF1B261E)
private val FrozenCardBg = Color(0xFF1A232C)

/**
 * Material 3 Pill Home dashboard supporting 3-Col Pills, 2-Col Pills, and Mini Chips
 * matching the HTML prototype, with vertical-dock edge clearance, live filtering, and Ask AI.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BentoHomeScreen(
    aiServices: List<AiService>,
    enabledServices: Set<String>,
    favoriteServices: Set<String>,
    loadedServiceNames: Set<String>,
    frozenServices: Set<String>,
    targetService: AiService,
    draft: String,
    layoutMode: String,
    searchQuery: String,
    searchVisible: Boolean,
    composerVisible: Boolean,
    hasVerticalDock: Boolean,
    onLayoutModeChange: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchVisibleChange: (Boolean) -> Unit,
    onComposerVisibleChange: (Boolean) -> Unit,
    onDraftChange: (String) -> Unit,
    onTargetChange: (AiService) -> Unit,
    onServiceSelected: (AiService) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenVault: () -> Unit,
    onPromptSubmit: (text: String, target: AiService) -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf<String?>(null) }

    val enabledList = remember(aiServices, enabledServices) {
        aiServices
            .distinctBy { it.name.trim().lowercase() }
            .filter { it.name in enabledServices }
    }
    val categories = remember(enabledList) {
        enabledList.map { it.category }.distinct().sortedBy { it.lowercase() }
    }
    val visible = remember(enabledList, favoriteServices, searchQuery, category) {
        val q = searchQuery.trim().lowercase()
        enabledList
            .filter { s ->
                (category == null || s.category == category) &&
                    (q.isEmpty() ||
                        s.name.lowercase().contains(q) ||
                        s.url.lowercase().contains(q) ||
                        s.category.lowercase().contains(q) ||
                        s.bestFor.any { it.lowercase().contains(q) })
            }
            .sortedWith(
                compareByDescending<AiService> { it.name in favoriteServices }
                    .thenBy { it.name.lowercase() }
            )
    }
    val favorites = remember(enabledList, favoriteServices) {
        enabledList.filter { it.name in favoriteServices }.sortedBy { it.name.lowercase() }
    }
    val openNow = remember(enabledList, loadedServiceNames) {
        enabledList.filter { it.name in loadedServiceNames }
    }
    val targetCandidates = remember(targetService, openNow, favorites) {
        (listOf(targetService) + openNow + favorites)
            .distinctBy { it.name }
            .take(12)
    }

    val normalizedMode = when {
        layoutMode.equals("chips", ignoreCase = true) -> "chips"
        layoutMode.equals("2col", ignoreCase = true) || layoutMode.equals("cards", ignoreCase = true) -> "2col"
        else -> "3col"
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (normalizedMode == "3col") 3 else 2),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = if (hasVerticalDock) 68.dp else 12.dp,
            top = 10.dp,
            bottom = if (hasVerticalDock) 36.dp else 104.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Prototype Top Switcher Bar: [3-Col | 2-Col | Chips] + [Ask AI]
        item(key = "hdr_controls", span = { GridItemSpan(maxLineSpan) }) {
            HomeControlsStrip(
                layoutMode = normalizedMode,
                composerVisible = composerVisible,
                onSelectMode = onLayoutModeChange,
                onToggleComposer = { onComposerVisibleChange(!composerVisible) }
            )
        }

        // 2. Always-visible Compact Search Pill Bar on Homepage
        item(key = "hdr_search", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = "Search ${enabledList.size} AI tools...",
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Search",
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = "Clear search",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.primary
                    )
                )
                AnimatedVisibility(visible = searchVisible || searchQuery.isNotBlank() || category != null) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "chip_all") {
                            FilterChip(
                                selected = category == null,
                                onClick = { category = null },
                                label = { Text("All") }
                            )
                        }
                        items(categories, key = { "chip_$it" }) { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = if (category == c) null else c },
                                label = { Text(c.replaceFirstChar { ch -> ch.uppercase() }) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Active Filter Banner when search or category filter is active
        if (searchQuery.isNotBlank() || category != null) {
            item(key = "hdr_filter_banner", span = { GridItemSpan(maxLineSpan) }) {
                val scheme = MaterialTheme.colorScheme
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainer,
                    border = BorderStroke(1.dp, scheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Found ${visible.size} result(s) for \"$searchQuery\""
                            } else {
                                "Category: $category (${visible.size})"
                            },
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Show All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    onSearchQueryChange("")
                                    category = null
                                    onSearchVisibleChange(false)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 4. Collapsible Prompt Composer
        if (composerVisible) {
            item(key = "hdr_composer", span = { GridItemSpan(maxLineSpan) }) {
                PromptComposer(
                    draft = draft,
                    onDraftChange = onDraftChange,
                    target = targetService,
                    candidates = targetCandidates,
                    onTargetChange = onTargetChange,
                    onVault = onOpenVault,
                    onSend = { onPromptSubmit(draft.trim(), targetService) }
                )
            }
        }

        // 5. Empty State or Services in Selected Pill Mode
        if (visible.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                val scheme = MaterialTheme.colorScheme
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 44.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainer,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = "No matching AI pills",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(CircleShape)
                            .clickable {
                                onSearchQueryChange("")
                                category = null
                            }
                    ) {
                        Text(
                            text = "Reset Filter",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        } else {
            when (normalizedMode) {
                "3col" -> {
                    items(visible, key = { "svc3_${it.name}" }) { service ->
                        Service3ColPill(
                            service = service,
                            isLoaded = service.name in loadedServiceNames,
                            isFrozen = service.name in frozenServices,
                            isFavorite = service.name in favoriteServices,
                            onClick = { onServiceSelected(service) },
                            onToggleFavorite = { onToggleFavorite(service.name) }
                        )
                    }
                }

                "2col" -> {
                    items(visible, key = { "svc2_${it.name}" }) { service ->
                        Service2ColPill(
                            service = service,
                            isLoaded = service.name in loadedServiceNames,
                            isFrozen = service.name in frozenServices,
                            isFavorite = service.name in favoriteServices,
                            onClick = { onServiceSelected(service) },
                            onToggleFavorite = { onToggleFavorite(service.name) }
                        )
                    }
                }

                else -> {
                    item(key = "chips_flow", span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visible.forEach { service ->
                                ServiceMiniChip(
                                    service = service,
                                    isLoaded = service.name in loadedServiceNames,
                                    isFrozen = service.name in frozenServices,
                                    isFavorite = service.name in favoriteServices,
                                    onClick = { onServiceSelected(service) },
                                    onLongClick = { onToggleFavorite(service.name) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeControlsStrip(
    layoutMode: String,
    composerVisible: Boolean,
    onSelectMode: (String) -> Unit,
    onToggleComposer: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Segmented Pill Switcher matching HTML prototype: 3-Col | 2-Col | Chips
        Surface(
            shape = CircleShape,
            color = scheme.background,
            border = BorderStroke(1.dp, scheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier.padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LayoutSwitchPill(
                    label = "3-Col",
                    active = layoutMode == "3col",
                    onClick = { onSelectMode("3col") }
                )
                LayoutSwitchPill(
                    label = "2-Col",
                    active = layoutMode == "2col",
                    onClick = { onSelectMode("2col") }
                )
                LayoutSwitchPill(
                    label = "Chips",
                    active = layoutMode == "chips",
                    onClick = { onSelectMode("chips") }
                )
            }
        }

        // Ask AI Quick Composer Toggle Pill
        Surface(
            shape = CircleShape,
            color = if (composerVisible) scheme.primary else scheme.surfaceContainerHighest,
            border = BorderStroke(1.dp, if (composerVisible) scheme.primary else scheme.outline),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onToggleComposer)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ElectricBolt,
                    contentDescription = "Ask AI",
                    tint = if (composerVisible) scheme.onPrimary else scheme.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Ask AI",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (composerVisible) scheme.onPrimary else scheme.primary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LayoutSwitchPill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (active) scheme.primary else Color.Transparent,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) scheme.onPrimary else scheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun serviceContainerColor(isLoaded: Boolean, isFrozen: Boolean): Color = when {
    isFrozen -> FrozenCardBg
    isLoaded -> ActiveCardBg
    else -> MaterialTheme.colorScheme.surfaceContainerLow
}

@Composable
private fun serviceBorderColor(isLoaded: Boolean, isFrozen: Boolean): Color = when {
    isFrozen -> FrozenBlue.copy(alpha = 0.6f)
    isLoaded -> ReadyActiveGreen.copy(alpha = 0.6f)
    else -> MaterialTheme.colorScheme.outlineVariant
}

private fun serviceDotColor(isFrozen: Boolean): Color =
    if (isFrozen) FrozenBlue else ReadyActiveGreen

private fun cleanDomain(url: String): String = try {
    java.net.URI(url).host?.removePrefix("www.") ?: "ai"
} catch (_: Exception) {
    "ai"
}

/**
 * 3-Col vertical stadium pill matching prototype HTML default layout.
 */
@Composable
private fun Service3ColPill(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val host = remember(service.url) { cleanDomain(service.url) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(34.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(34.dp),
        color = serviceContainerColor(isLoaded, isFrozen),
        border = BorderStroke(1.dp, serviceBorderColor(isLoaded, isFrozen))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TonalMonogramAvatar(name = service.name, size = 32.dp, fontSizeSp = 11)

            Spacer(Modifier.height(6.dp))

            Text(
                text = service.name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Spacer(Modifier.height(2.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(serviceDotColor(isFrozen))
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = host,
                    fontSize = 9.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * 2-Col horizontal full-stadium pill matching prototype HTML 2-Col layout.
 */
@Composable
private fun Service2ColPill(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val host = remember(service.url) { cleanDomain(service.url) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = serviceContainerColor(isLoaded, isFrozen),
        border = BorderStroke(1.dp, serviceBorderColor(isLoaded, isFrozen))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TonalMonogramAvatar(name = service.name, size = 32.dp, fontSizeSp = 11)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(serviceDotColor(isFrozen))
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = host,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * Compact flowing Mini Chip matching prototype HTML Chips layout.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServiceMiniChip(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        shape = CircleShape,
        color = serviceContainerColor(isLoaded, isFrozen),
        border = BorderStroke(1.dp, serviceBorderColor(isLoaded, isFrozen)),
        modifier = Modifier
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            TonalMonogramAvatar(name = service.name, size = 24.dp, fontSizeSp = 10)
            Text(
                text = service.name,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = scheme.onSurface
            )
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(11.dp)
                )
            }
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(serviceDotColor(isFrozen))
            )
        }
    }
}

@Composable
private fun PromptComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    target: AiService,
    candidates: List<AiService>,
    onTargetChange: (AiService) -> Unit,
    onVault: () -> Unit,
    onSend: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedBorder(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 10.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ask anything…") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    AssistChip(
                        onClick = { menuOpen = true },
                        label = {
                            Text(
                                text = target.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp)
                            )
                        },
                        leadingIcon = {
                            TonalMonogramAvatar(name = target.name, size = 18.dp, fontSizeSp = 8)
                        },
                        trailingIcon = {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    )
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        candidates.forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.name) },
                                onClick = {
                                    onTargetChange(s)
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = onVault) {
                    Icon(
                        Icons.Rounded.ElectricBolt,
                        contentDescription = "Prompt Vault",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                FilledIconButton(onClick = onSend, enabled = draft.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
