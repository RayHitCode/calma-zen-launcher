package com.zen.calma.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.zen.calma.domain.ZenThemeMode

private val ZenDarkScheme = darkColorScheme(
  primary = ZenDarkPrimary,
  onPrimary = ZenDarkOnPrimary,
  secondary = ZenDarkPrimary,
  onSecondary = ZenDarkOnPrimary,
  background = ZenDarkBackground,
  onBackground = ZenDarkOnBackground,
  surface = ZenDarkSurface,
  onSurface = ZenDarkOnBackground,
  surfaceVariant = ZenDarkSurfaceVariant,
  onSurfaceVariant = ZenDarkOnSurfaceVariant,
  outline = ZenDarkOutline,
  outlineVariant = ZenDarkOutline
)

private val ZenPaperScheme = lightColorScheme(
  primary = ZenPaperPrimary,
  onPrimary = ZenPaperOnPrimary,
  secondary = ZenPaperPrimary,
  onSecondary = ZenPaperOnPrimary,
  background = ZenPaperBackground,
  onBackground = ZenPaperOnBackground,
  surface = ZenPaperSurface,
  onSurface = ZenPaperOnBackground,
  surfaceVariant = ZenPaperSurfaceVariant,
  onSurfaceVariant = ZenPaperOnSurfaceVariant,
  outline = ZenPaperOutline,
  outlineVariant = ZenPaperOutline
)

@Composable
fun CalmaTheme(
  themeMode: ZenThemeMode = ZenThemeMode.DARK_ZEN,
  content: @Composable () -> Unit
) {
  val useDark = when (themeMode) {
    ZenThemeMode.DARK_ZEN -> true
    ZenThemeMode.PAPER_ZEN -> false
    ZenThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val colorScheme = if (useDark) ZenDarkScheme else ZenPaperScheme
  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !useDark
      controller.isAppearanceLightNavigationBars = !useDark
    }
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = ZenTypography,
    content = content
  )
}
