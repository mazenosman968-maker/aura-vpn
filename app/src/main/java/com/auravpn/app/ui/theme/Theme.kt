package com.auravpn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Colors from docs/design-b.html */
object Aura {
    val Bg = Color(0xFF0B0E12)
    val Card = Color(0xFF151A21)
    val Ico = Color(0xFF1A1F27)
    val Border = Color(0xFF232A34)
    val Divider = Color(0xFF1F252E)
    val Outline = Color(0xFF2A303B)
    val Accent = Color(0xFF24E39B)
    val Accent2 = Color(0xFF0FA874)
    val OnAccent = Color(0xFF04140D)
    val Red = Color(0xFFFF7A7A)
    val Yellow = Color(0xFFF5C542)
    val Muted = Color(0xFF8A94A6)
    val Star = Color(0xFF3A4250)
    val Text = Color.White
    val Purple1 = Color(0xFF7B5CFF)
    val Purple2 = Color(0xFFA78BFA)
    val AdBg = Color(0xFFF3F3F3)
    val AdText = Color(0xFF555555)
    val AdBadge = Color(0xFFF5B400)
    val NavCapsule = Brush.horizontalGradient(listOf(Purple1, Purple2))
}

/** Design px → dp/sp. The reference phone is 312 px wide inside its frame; [LocalScale] maps it to this screen. */
val LocalScale = staticCompositionLocalOf { 1f }

val Number.u: Dp @Composable @ReadOnlyComposable get() = (toFloat() * LocalScale.current).dp
val Number.us: TextUnit @Composable @ReadOnlyComposable get() = (toFloat() * LocalScale.current).sp

@Composable
fun AuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Aura.Accent, onPrimary = Aura.OnAccent,
            background = Aura.Bg, surface = Aura.Card, onSurface = Aura.Text, onBackground = Aura.Text,
        ),
        content = content,
    )
}
