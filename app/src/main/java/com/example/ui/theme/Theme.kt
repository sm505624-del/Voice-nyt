package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StudioLightColorScheme =
  lightColorScheme(
    primary = MainHeroCoral,
    onPrimary = Color.White,
    primaryContainer = MainHeroSoft,
    onPrimaryContainer = ComicInk,
    secondary = SidekickCobalt,
    onSecondary = Color.White,
    secondaryContainer = SidekickSoft,
    onSecondaryContainer = ComicInk,
    tertiary = DuetGold,
    onTertiary = ComicInk,
    background = StudioCream,
    onBackground = ComicInk,
    surface = StudioSurface,
    onSurface = ComicInk,
    surfaceVariant = StudioSurfaceMuted,
    onSurfaceVariant = ComicInkMuted,
    outline = ComicOutline,
    error = StudioCrimson,
    onError = Color.White,
  )

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = StudioLightColorScheme,
    typography = Typography,
    content = content,
  )
}
