package com.foss.aihub.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

data class TonalPalette(val bg: Color, val fg: Color)

/** Warm Material 3 tonal monogram palettes (zero neon). */
val TonalAvatarPalettes = listOf(
    TonalPalette(Color(0xFF2E2633), Color(0xFFCBBCE0)),
    TonalPalette(Color(0xFF22302C), Color(0xFFA3CCC1)),
    TonalPalette(Color(0xFF232936), Color(0xFFACC0E3)),
    TonalPalette(Color(0xFF3E482E), Color(0xFFC9DF9F)),
    TonalPalette(Color(0xFF382824), Color(0xFFE0B7A8)),
    TonalPalette(Color(0xFF34242D), Color(0xFFD9ACC4))
)

fun tonalPaletteFor(name: String): TonalPalette {
    val idx = (name.trim().lowercase().hashCode() and 0x7FFFFFFF) % TonalAvatarPalettes.size
    return TonalAvatarPalettes[idx]
}

fun serviceMonogram(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return if (parts.size >= 2) {
        "${parts[0].first()}${parts[1].first()}".uppercase()
    } else {
        name.trim().take(2).uppercase().ifEmpty { "AI" }
    }
}

@Composable
fun TonalMonogramAvatar(
    name: String,
    size: Dp,
    fontSizeSp: Int,
    modifier: Modifier = Modifier
) {
    val palette = remember(name) { tonalPaletteFor(name) }
    val monogram = remember(name) { serviceMonogram(name) }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            fontWeight = FontWeight.Bold,
            fontSize = fontSizeSp.sp,
            color = palette.fg,
            maxLines = 1
        )
    }
}
