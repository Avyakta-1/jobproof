package com.jobproof.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.jobproof.app.data.ThemeMode

val LocalJobProofColors = staticCompositionLocalOf { LightJobProofColors }

object JPTheme {
  val colors: JobProofColors
    @Composable get() = LocalJobProofColors.current
}

@Composable
fun JobProofTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit
) {
  val dark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }
  val jpColors = if (dark) DarkJobProofColors else LightJobProofColors
  val m3Scheme = if (dark) {
    darkColorScheme(
      primary = jpColors.accent,
      background = jpColors.background,
      surface = jpColors.surface,
      surfaceVariant = jpColors.surfaceElevated,
      onPrimary = androidx.compose.ui.graphics.Color.White,
      onBackground = jpColors.labelPrimary,
      onSurface = jpColors.labelPrimary,
      onSurfaceVariant = jpColors.labelSecondary,
      error = jpColors.destructive
    )
  } else {
    lightColorScheme(
      primary = jpColors.accent,
      background = jpColors.background,
      surface = jpColors.surface,
      surfaceVariant = jpColors.surfaceElevated,
      onPrimary = androidx.compose.ui.graphics.Color.White,
      onBackground = jpColors.labelPrimary,
      onSurface = jpColors.labelPrimary,
      onSurfaceVariant = jpColors.labelSecondary,
      error = jpColors.destructive
    )
  }

  CompositionLocalProvider(LocalJobProofColors provides jpColors) {
    MaterialTheme(
      colorScheme = m3Scheme,
      typography = JobProofTypography,
      content = content
    )
  }
}
