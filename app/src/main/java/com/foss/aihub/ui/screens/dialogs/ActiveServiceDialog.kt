package com.foss.aihub.ui.screens.dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.foss.aihub.R
import com.foss.aihub.models.AiService
import com.foss.aihub.ui.components.TonalMonogramAvatar

private val ActivePillGreen = Color(0xFF7CC488)
private val ActivePillBg = Color(0xFF1C2A20)
private val ActiveBadgeBg = Color(0xFF1C3022)
private val ActivePillBorder = Color(0xFF2F4736)

private val FrozenPillBlue = Color(0xFF7AB8F5)
private val FrozenPillBg = Color(0xFF1B2631)
private val FrozenBadgeBg = Color(0xFF1B2B3A)
private val FrozenPillBorder = Color(0xFF2D4052)

@Composable
fun ActiveServicesDialog(
    activeServices: List<AiService>,
    selectedServiceId: String,
    frozenServices: Set<String> = emptySet(),
    onServiceSelected: (AiService) -> Unit,
    onKillService: (AiService) -> Unit,
    onToggleFreeze: (AiService) -> Unit = {},
    onFreezeAllBackground: () -> Unit = {},
    onFreezeAndExit: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val totalCount = activeServices.size
    val frozenCount = activeServices.count { it.name in frozenServices }
    val runningCount = totalCount - frozenCount

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        AnimatedVisibility(
            visible = true,
            enter = scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(animationSpec = tween(220)),
            exit = scaleOut(targetScale = 0.88f) + fadeOut(animationSpec = tween(180))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .wrapContentHeight()
                    .shadow(20.dp, shape = RoundedCornerShape(38.dp), clip = false),
                shape = RoundedCornerShape(38.dp),
                color = scheme.surfaceContainer,
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.title_active_ai_services),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = (-0.2).sp,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Live Process & RAM Freeze Manager",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontStyle = FontStyle.Italic,
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_close),
                                    tint = scheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    // Summary Capsule Pill
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = CircleShape,
                        color = scheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, scheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Active: $runningCount",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontStyle = FontStyle.Italic,
                                    color = ActivePillGreen
                                )
                                Text(
                                    text = "|",
                                    fontSize = 12.sp,
                                    color = scheme.outline
                                )
                                Text(
                                    text = "Frozen: $frozenCount (0% CPU)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic,
                                    color = FrozenPillBlue
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (runningCount > 0) ActivePillBg else FrozenPillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (runningCount > 0) ActivePillBorder else FrozenPillBorder
                                )
                            ) {
                                Text(
                                    text = if (runningCount > 0) "$runningCount Live" else "0% CPU • RAM Saved",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (runningCount > 0) ActivePillGreen else FrozenPillBlue,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Two Side-by-Side Full Pill Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.primaryContainer,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onFreezeAllBackground)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = FrozenPillBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Freeze Background",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = scheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, scheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onFreezeAndExit)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Freeze & Exit",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontStyle = FontStyle.Italic,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Running / Frozen AI Service Rows (Full Stadium Pills)
                    if (activeServices.isEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = CircleShape,
                            color = scheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, scheme.outlineVariant)
                        ) {
                            Text(
                                text = "No active or frozen AI tabs. Tap any AI pill on Home to launch.",
                                fontSize = 11.5.sp,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 300.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(
                                activeServices.distinctBy { it.name },
                                key = { index, service -> "${service.name}_$index" }
                            ) { _, service ->
                                val isSelected = service.name == selectedServiceId
                                val isFrozen = service.name in frozenServices
                                ActiveServiceDialogItem(
                                    service = service,
                                    isSelected = isSelected,
                                    isFrozen = isFrozen,
                                    onSelect = { onServiceSelected(service) },
                                    onToggleFreeze = { onToggleFreeze(service) },
                                    onKill = { onKillService(service) }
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
private fun ActiveServiceDialogItem(
    service: AiService,
    isSelected: Boolean,
    isFrozen: Boolean,
    onSelect: () -> Unit,
    onToggleFreeze: () -> Unit,
    onKill: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow),
        label = "press_scale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onSelect
            ),
        shape = CircleShape,
        color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) scheme.primary.copy(alpha = 0.52f) else scheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TonalMonogramAvatar(
                name = service.name,
                size = 42.dp,
                fontSizeSp = 14
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = CircleShape,
                    color = if (isFrozen) FrozenBadgeBg else ActiveBadgeBg,
                    border = BorderStroke(
                        1.dp,
                        if (isFrozen) Color(0xFF2C455C) else Color(0xFF2D4F37)
                    ),
                    modifier = Modifier.padding(top = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isFrozen) Icons.Rounded.AcUnit else Icons.Rounded.ElectricBolt,
                            contentDescription = null,
                            tint = if (isFrozen) FrozenPillBlue else ActivePillGreen,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = if (isFrozen) "FROZEN • 0% CPU" else "ACTIVE",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                            color = if (isFrozen) FrozenPillBlue else ActivePillGreen
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Freeze / Wake Circle Button
                Surface(
                    shape = CircleShape,
                    color = if (isFrozen) scheme.surfaceContainerLow else FrozenBadgeBg,
                    border = BorderStroke(
                        1.dp,
                        if (isFrozen) scheme.outline else Color(0xFF324E69)
                    ),
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFreeze)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.AcUnit,
                            contentDescription = if (isFrozen) "Wake" else "Freeze",
                            tint = FrozenPillBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Kill Circle Button (for background/non-selected tabs)
                if (!isSelected) {
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onKill)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_remove_service),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Select Check Circle Button
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) scheme.primary else scheme.surfaceContainerLow,
                    border = if (isSelected) null else BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSelect)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = stringResource(R.string.label_selected),
                            tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
