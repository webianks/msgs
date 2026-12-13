package com.webianks.msgs.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Contact avatar: the contact's initial on one of the Material 3 Expressive shapes. Each contact
 * always gets the same shape and colour pair, so conversations are easy to tell apart at a glance.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val key = abs(name.hashCode())
    val polygon = Shapes[key % Shapes.size]
    val (container, content) = Palette[(key / Shapes.size) % Palette.size]
    val letter = name.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
    Box(
        modifier = modifier
            .size(size)
            .clip(polygon.toShape())
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter,
            color = content,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.4f).sp,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val Shapes = listOf(
    MaterialShapes.Cookie9Sided,
    MaterialShapes.Sunny,
    MaterialShapes.Clover4Leaf,
    MaterialShapes.Cookie6Sided,
    MaterialShapes.Pentagon,
    MaterialShapes.SoftBurst,
    MaterialShapes.Gem,
    MaterialShapes.Arch,
)

// Fixed pastel container + dark content pairs; readable in light and dark themes.
private val Palette = listOf(
    Color(0xFFFFD8E4) to Color(0xFF633B48),
    Color(0xFFD1E4FF) to Color(0xFF001D36),
    Color(0xFFC4EED0) to Color(0xFF00210E),
    Color(0xFFFFDDB3) to Color(0xFF2A1800),
    Color(0xFFEADDFF) to Color(0xFF21005D),
    Color(0xFFB8F1EE) to Color(0xFF00201F),
    Color(0xFFFFDAD6) to Color(0xFF410002),
)
