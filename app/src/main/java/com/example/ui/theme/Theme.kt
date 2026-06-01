package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = EditorialPurpleDark,
    secondary = EditorialAmber,
    background = EditorialBgDark,
    surface = SurfaceDark,
    outline = EditorialBorder,
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onBackground = EditorialTextDark,
    onSurface = EditorialTextDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EditorialPurple,
    secondary = EditorialAmber,
    background = EditorialBgLight,
    surface = EditorialBackgroundAlt,
    outline = EditorialBorder,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = EditorialTextLight,
    onSurface = EditorialTextLight,
  )

@Composable
fun MyApplicationTheme(
  darkThemeMode: String = "system",
  accentColorKey: String = "purple",
  content: @Composable () -> Unit,
) {
  val darkTheme = when (darkThemeMode) {
    "light" -> false
    "dark" -> true
    else -> isSystemInDarkTheme()
  }

  val primaryColor = when (accentColorKey) {
    "teal" -> Color(0xFF00796B)
    "amber" -> Color(0xFFD97706)
    "rose" -> Color(0xFFDB2777)
    "emerald" -> Color(0xFF059669)
    else -> Color(0xFF6750A4) // purple
  }

  val primaryColorDark = when (accentColorKey) {
    "teal" -> Color(0xFF4DB6AC)
    "amber" -> Color(0xFFFBBF24)
    "rose" -> Color(0xFFF472B6)
    "emerald" -> Color(0xFF34D399)
    else -> Color(0xFFD0BCFF) // purple
  }

  val primaryContainer = when (accentColorKey) {
    "teal" -> Color(0xFFE0F2F1)
    "amber" -> Color(0xFFFEF3C7)
    "rose" -> Color(0xFFFCE7F3)
    "emerald" -> Color(0xFFD1FAE5)
    else -> Color(0xFFEADDFF) // purple
  }

  val primaryContainerDark = when (accentColorKey) {
    "teal" -> Color(0xFF004D40)
    "amber" -> Color(0xFF78350F)
    "rose" -> Color(0xFF701A75)
    "emerald" -> Color(0xFF064E3B)
    else -> Color(0xFF4F378B) // purple
  }

  val colorScheme = if (darkTheme) {
    darkColorScheme(
      primary = primaryColorDark,
      secondary = EditorialAmber,
      background = EditorialBgDark,
      surface = SurfaceDark,
      outline = EditorialBorder,
      onPrimary = Color.Black,
      onSecondary = Color.Black,
      onBackground = EditorialTextDark,
      onSurface = EditorialTextDark,
      primaryContainer = primaryContainerDark
    )
  } else {
    lightColorScheme(
      primary = primaryColor,
      secondary = EditorialAmber,
      background = EditorialBgLight,
      surface = EditorialBackgroundAlt,
      outline = EditorialBorder,
      onPrimary = Color.White,
      onSecondary = Color.White,
      onBackground = EditorialTextLight,
      onSurface = EditorialTextLight,
      primaryContainer = primaryContainer
    )
  }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
