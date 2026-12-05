package com.foss.aihub.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.foss.aihub.ui.components.frostedBorder

private val ActiveGreen = Color(0xFF4CAF50)
private val FrozenBlue = Color(0xFF29B6F6)

/**
 * New Home dashboard.
 *
 * Everything lives in ONE LazyVerticalGrid so the whole page scrolls together
 * (header, composer, rows, chips and the service grid). Full-width blocks use
 * GridItemSpan(maxLineSpan).
 *
 * Layout: telemetry strip -> prompt composer (with target picker) -> favorites ->
 * open now -> search + category chips -> services grid.
 *
 * The prompt draft is hoisted to the caller so the Quick Prompt Vault can fill it.
 */
@Composable
fun BentoHomeScreen(
    aiServices: List<AiService>,
    enabledServices: Set<String>,
    favoriteServices: Set<String>,
    loadedServiceNames: Set<String>,
    frozenServices: Set<String>,
    targetService: AiService,
    draft: String,
    onDraftChange: (String) -> Unit,
    onTargetChange: (AiService) -> Unit,
    onServiceSelected: (AiService) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onFreezeAllBackground: () -> Unit,
    onRequestNewAi: () -> Unit,
    onOpenVault: () -> Unit,
    onPromptSubmit: (text: String, target: AiService) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }

    // Heavy work (distinct/filter/sort over 160+ services) is cached with remember.
    // WHY: before, distinctBy ran inside the grid call on every recomposition.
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

    // loadedServiceNames / frozenServices are live snapshot collections: read them directly
    // (NOT inside remember with them as keys - the key would never change).
    val openNow = enabledList.filter { it.name in loadedServiceNames }
    val frozenCount = loadedServiceNames.count { it in frozenServices }
    val activeCount = loadedServiceNames.size - frozenCount

    val targetCandidates = (listOf(targetService) + openNow + favorites)
        .distinctBy { it.name }
        .take(12)

    val searching = query.isNotBlank() || category != null

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 152.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Telemetry strip
        item(key = "hdr_telemetry", span = { GridItemSpan(maxLineSpan) }) {
            TelemetryStrip(
                activeCount = activeCount,
                frozenCount = frozenCount,
                canFreezeAll = activeCount > 0,
                onFreezeAll = onFreezeAllBackground,
                onAddCustom = onRequestNewAi
            )
        }

        // 2. Prompt composer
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

        // 3. Favorites (hidden while searching to keep results clean)
        if (!searching && favorites.isNotEmpty()) {
            item(key = "hdr_favorites", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Favorites")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favorites, key = { "fav_${it.name}" }) { s ->
                            MiniTile(
                                service = s,
                                dot = statusColor(s.name in loadedServiceNames, s.name in frozenServices),
                                onClick = { onServiceSelected(s) }
                            )
                        }
                    }
                }
            }
        }

        // 4. Open now
        if (!searching && openNow.isNotEmpty()) {
            item(key = "hdr_open", span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Open now")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(openNow, key = { "open_${it.name}" }) { s ->
                            MiniTile(
                                service = s,
                                dot = statusColor(true, s.name in frozenServices),
                                onClick = { onServiceSelected(s) }
                            )
                        }
                    }
                }
            }
        }

        // 5. Search + category chips
        item(key = "hdr_search", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("All services (${enabledList.size})")
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search services") },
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

        // 6. Services grid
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
        } else {
            // names are unique after distinctBy -> stable keys -> proper item animations
            items(visible, key = { "svc_${it.name}" }) { service ->
                BentoServiceCard(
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

private fun statusColor(isLoaded: Boolean, isFrozen: Boolean): Color? = when {
    isFrozen -> FrozenBlue
    isLoaded -> ActiveGreen
    else -> null
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun TelemetryStrip(
    activeCount: Int,
    frozenCount: Int,
    canFreezeAll: Boolean,
    onFreezeAll: () -> Unit,
    onAddCustom: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .frostedBorder(RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = "$activeCount Active", color = ActiveGreen, showDot = true)
                StatusPill(text = "❄️ $frozenCount Frozen", color = FrozenBlue, showDot = false)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canFreezeAll) {
                    ElevatedButton(
                        onClick = onFreezeAll,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = Color(0xFF0288D1).copy(alpha = 0.85f),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Freeze All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onAddCustom,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color, showDot: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        if (showDot) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(5.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}

/**
 * Prompt composer: write once, choose WHERE it goes (target chip), send.
 * The old design mixed search and prompt in one field, so typing "go" opened Gemini instead
 * of asking. Search now lives in its own field below.
 */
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

/** Small round tile used in the Favorites / Open-now rows. */
@Composable
private fun MiniTile(service: AiService, dot: Color?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(service.accentColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    service.name.take(2).uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = service.accentColor
                )
            }
            if (dot != null) {
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.background)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(dot)
                )
            }
        }
        Text(
            text = service.name,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BentoServiceCard(
    service: AiService,
    isLoaded: Boolean,
    isFrozen: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .frostedBorder(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(service.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = service.name.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = service.accentColor
                    )
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFFFFB300)
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = service.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )

            val host = remember(service.url) {
                try {
                    java.net.URI(service.url).host ?: ""
                } catch (_: Exception) {
                    ""
                }
            }
            Text(
                text = host.removePrefix("www.").ifEmpty { "AI Platform" },
                style = MaterialTheme.typography.bodySmall,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            val statusColor = when {
                isFrozen -> FrozenBlue
                isLoaded -> ActiveGreen
                else -> MaterialTheme.colorScheme.outline
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when {
                        isFrozen -> "Frozen"
                        isLoaded -> "Active"
                        else -> "Ready"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColor
                )
            }
        }
    }
}
