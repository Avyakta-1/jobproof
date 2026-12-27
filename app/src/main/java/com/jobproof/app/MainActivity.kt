package com.jobproof.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import com.jobproof.app.data.ThemeMode
import com.jobproof.app.ui.JobProofRoot
import com.jobproof.app.ui.JobProofViewModel
import com.jobproof.app.ui.theme.JobProofTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val app = application as JobProofApp
    val viewModel = JobProofViewModel(
      context = applicationContext,
      database = app.database,
      photoStorage = app.photoStorage,
      pdfGenerator = app.pdfGenerator,
      pairImageRenderer = app.pairImageRenderer,
      backupManager = app.backupManager
    )

    setContent {
      val profile by viewModel.profile.collectAsState()
      val isDark = when (profile.themeModeEnum) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
      }

      LaunchedEffect(isDark) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightStatusBars = !isDark
        controller.isAppearanceLightNavigationBars = !isDark
      }

      JobProofTheme(themeMode = profile.themeModeEnum) {
        JobProofRoot(viewModel = viewModel)
      }
    }
  }
}
