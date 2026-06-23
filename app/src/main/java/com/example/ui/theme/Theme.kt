package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = NeonCyan,
    secondary = NeonMagenta,
    tertiary = NeonPurple,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onBackground = WhiteMain,
    onSurface = WhiteMain,
    onPrimary = DarkBackground,
    onSecondary = WhiteMain
  )

private val LightColorScheme = DarkColorScheme // Force gaming dark theme for NovaPSP

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force Dark theme for premium consoles
  dynamicColor: Boolean = false, // Preserve brand cyber coloring
  content: @Composable () -> Unit,
) {
  val colorScheme = DarkColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
