package io.github.acxxcxx.zecwear.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Deep navy and teal, the same family as the watch's "Shielded" theme.
private val Navy = Color(0xFF0B1F33)
private val NavyRaised = Color(0xFF14304A)
private val NavyHigh = Color(0xFF1C3D5C)
private val Teal = Color(0xFF4FD1C5)
private val TealDeep = Color(0xFF00695F)
private val TealSoft = Color(0xFFCDEFEB)
private val Ink = Color(0xFF0E1A26)
private val Mist = Color(0xFFF4F7F9)
private val MistRaised = Color(0xFFE6EDF2)
private val Amber = Color(0xFFE0A526)

private val LightColors =
    lightColorScheme(
        primary = TealDeep,
        onPrimary = Color.White,
        primaryContainer = TealSoft,
        onPrimaryContainer = Ink,
        secondary = Navy,
        onSecondary = Color.White,
        tertiary = Amber,
        onTertiary = Ink,
        background = Mist,
        onBackground = Ink,
        surface = Mist,
        onSurface = Ink,
        surfaceContainerHighest = MistRaised,
        surfaceContainerHigh = MistRaised,
        surfaceContainer = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        primary = Teal,
        onPrimary = Navy,
        primaryContainer = NavyHigh,
        onPrimaryContainer = TealSoft,
        secondary = TealSoft,
        onSecondary = Navy,
        tertiary = Amber,
        onTertiary = Ink,
        background = Navy,
        onBackground = Mist,
        surface = Navy,
        onSurface = Mist,
        surfaceContainerHighest = NavyRaised,
        surfaceContainerHigh = NavyRaised,
        surfaceContainer = NavyRaised,
    )

/** The phone app's colours. Follows the system light or dark setting. */
@Composable
fun ZecwearTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}
