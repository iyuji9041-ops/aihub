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
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Label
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foss.aihub.models.AiService
import com.foss.aihub.ui.components.frostedBorder

private val ActiveGreen = Color(0xFF75F98A)
private val FrozenBlue = Color(0xFF9DD2FF)
private val ReadyDotGreen = Color(0xFF81C784)

/**
 * Home dashboard supporting both 2-column pill cards and compact flowing chips,
 * plus collapsible search/category filter and quick prompt composer.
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
    searchVisible: Boolean,
    composerVisible: Boolean,
    onLayoutModeChange: (String) -> Unit,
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
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }

    val enabledList = remember(aiServices, enabledServices) {
        aiServices
            .distinctBy { it.name.trim().lowercase() }
            .filter { it.name in enabledServices }
    }
    val categories = remember(enabledList) {
        enabledList.map { it.category }.distinct().sortedBy { it.lowercase() }
    }
    val visible = remember(enabledList, favoriteServices, query, category) {
        val q = query.trim().lowercase()
        enabledList
            .filter { s ->
                (category == null || s.category == category) &&
                    (q.isEmpty() || s.name.lowercase().contains(q) || s.url.lowercase().contains(q))
            }
            .sortedWith(
                compareByDescending<AiService> { it.name in favoriteServices }
                    .thenBy { it.name.lowercase() }
            )
    }
    val favorites = remember(enabledList, favoriteServices) {
        enabledList.filter { it.name in favoriteServices }.sortedBy { it.name.lowercase() }
    }
    val openNow = enabledList.filter { it.name in loadedServiceNames }
    val targetCandidates = (listOf(targetService) + openNow + favorites)
        .distinctBy { it.name }
        .take(12)

    val isChipsMode = layoutMode.equals("chips", ignoreCase = true)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Sleek Home Bar: [Cards | Chips] toggle + [Search] + [Ask AI]
        item(key = "hdr_controls", span = { GridItemSpan(maxLineSpan) }) {
            HomeControlsStrip(
                isChipsMode = isChipsMode,
                searchVisible = searchVisible,
                composerVisible = composerVisible,
                onSelectCards = { onLayoutModeChange("cards") },
                onSelectChips = { onLayoutModeChange("chips") },
                onToggleSearch = {
                    if (searchVisible) {
                        query = ""
                        category = null
                    }
                    onSearchVisibleChange(!searchVisible)
                },
                onToggleComposer = { onComposerVisibleChange(!composerVisible) }
            )
        }

        // 2. Collapsible Prompt Composer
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

        // 3. Collapsible Search + Category Filter Chips
        if (searchVisible) {
            item(key = "hdr_search", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search ${enabledList.size} services...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            AnimatedVisibility(visible = query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    )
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

        // 4. Services List: either 2-column pill cards OR compact flowing chips
        if (visible.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = "No services match your search",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                )
            }
        } else if (isChipsMode) {
            item(key = "chips_flow", span = { GridItemSpan(maxLineSpan) }) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    visible.forEach { service ->
                        ServiceCompactChip(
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
        } else {
            items(visible, key = { "svc_${it.name}" }) { service ->
                ServiceColumnCard(
                    service = service,
                    isLoaded = service.name in loadedServiceNames,
                    isFrozen = service.name in frozenServices,
                    isFavorite = service.name in favoriteServices,
                    onClick = { onServiceSelected(service) },
                    onToggleFavorite = { onToggleFavorite(service.name) }
                )
            }
        }
    }
}

@Composable
private fun HomeControlsStrip(
    isChipsMode: Boolean,
    searchVisible: Boolean,
    composerVisible: Boolean,
    onSelectCards: () -> Unit,
    onSelectChips: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleComposer: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Segmented Cards / Chips Switcher
        Surface(
            shape = CircleShape,
            color = scheme.surfaceContainerLow,
            border = BorderStroke(0.8.dp, scheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlPill(
                    icon = Icons.Rounded.GridView,
                    label = "Cards",
                    active = !isChipsMode,
                    onClick = onSelectCards
                )
                ControlPill(
                    icon = Icons.Rounded.Label,
                    label = "Chips",
                    active = isChipsMode,
                    onClick = onSelectChips
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ControlPill(
                icon = Icons.Rounded.Search,
                label = "Search",
                active = searchVisible,
                bordered = true,
                onClick = onToggleSearch
            )
            ControlPill(
                icon = Icons.Rounded.ElectricBolt,
                label = "Ask AI",
                active = composerVisible,
                bordered = true,
                onClick = onToggleComposer
            )
        }
    }
}

@Composable
private fun ControlPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    bordered: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (active) scheme.primaryContainer else if (bordered) scheme.surfaceContainerLow else Color.Transparent,
        border = if (bordered) {
            BorderStroke(
                0.8.dp,
                if (active) scheme.primary.copy(alpha = 0.55f) else scheme.outlineVariant.copy(alpha = 0.35f)
            )
        } else null,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

private fun serviceBorderColor(
    isLoaded: Boolean,
    isFrozen: Boolean,
    fallback: Color
): Color = when {
    isFrozen -> FrozenBlue.copy(alpha = 0.7f)
    isLoaded -> ActiveGreen.copy(alpha = 0.65f)
    else -> fallback
}

private fun serviceDotColor(isLoaded: Boolean, isFrozen: Boolean): Color = when {
    isFrozen -> FrozenBlue
    isLoaded -> ActiveGreen
    else -> ReadyDotGreen
}

@Composable
private fun ServiceAvatar(service: AiService, size: Dp, fontSizeSp: Int) {
    val initials = remember(service.name) {
        val parts = service.name.trim().split(Regex("\\s+"))
        if (parts.size >= 2) {
            "${parts[0].first()}${parts[1].first()}".uppercase()
        } else {
            service.name.take(2).uppercase()
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(service.accentColor.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            color = service.accentColor,
            maxLines = 1
        )
    }
}

/**
 * 2-column pill card matching prototype Image 4:
 * circular monogram avatar, title, status dot + domain, and favorite star.
 */
@Composable
private fun ServiceColumnCard(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = serviceBorderColor(isLoaded, isFrozen, scheme.outlineVariant.copy(alpha = 0.35f))
    val dotColor = serviceDotColor(isLoaded, isFrozen)
    val host = remember(service.url) {
        try {
            java.net.URI(service.url).host?.removePrefix("www.") ?: "AI"
        } catch (_: Exception) {
            "AI"
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(if (isLoaded || isFrozen) 1.dp else 0.8.dp, borderColor),
        tonalElevation = if (isLoaded) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServiceAvatar(service = service, size = 34.dp, fontSizeSp = 12)

            Spacer(Modifier.width(9.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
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
                            .background(dotColor)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = host,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = scheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Compact flowing pill chip matching prototype Image 1:
 * circular monogram avatar, service name, and active/frozen status dot.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ServiceCompactChip(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val borderColor = serviceBorderColor(isLoaded, isFrozen, scheme.outlineVariant.copy(alpha = 0.35f))
    val dotColor = serviceDotColor(isLoaded, isFrozen)

    Surface(
        shape = CircleShape,
        color = scheme.surfaceContainerLow,
        border = BorderStroke(if (isLoaded || isFrozen) 1.1.dp else 0.8.dp, borderColor),
        tonalElevation = if (isLoaded) 2.dp else 0.dp,
        modifier = Modifier
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ServiceAvatar(service = service, size = 26.dp, fontSizeSp = 11)
            Text(
                text = service.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = scheme.onSurface
            )
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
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
        tonalElevation = 2.dp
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
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(target.accentColor.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    target.name.take(1).uppercase(),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = target.accentColor
                                )
                            }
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
