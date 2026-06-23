package com.example.transmute

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.transmute.theme.TransmuteTheme
import com.example.transmute.ui.main.MainScreenViewModel
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    PDFBoxResourceLoader.init(applicationContext)

    val pdfUri = getPdfUriFromIntent(intent)

    enableEdgeToEdge()
    setContent {
      val viewModel: MainScreenViewModel = viewModel()
      val themeMode by viewModel.themeMode.collectAsState()
      val accentTheme by viewModel.accentTheme.collectAsState()

      LaunchedEffect(Unit) {
        viewModel.loadPreferences(applicationContext)
      }

      val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
      }

      TransmuteTheme(darkTheme = darkTheme, accentTheme = accentTheme) { 
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { 
          MainNavigation(pdfUri) 
        } 
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    val pdfUri = getPdfUriFromIntent(intent)
    setContent {
      val viewModel: MainScreenViewModel = viewModel()
      val themeMode by viewModel.themeMode.collectAsState()
      val accentTheme by viewModel.accentTheme.collectAsState()

      LaunchedEffect(Unit) {
        viewModel.loadPreferences(applicationContext)
      }

      val darkTheme = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
      }

      TransmuteTheme(darkTheme = darkTheme, accentTheme = accentTheme) { 
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { 
          MainNavigation(pdfUri) 
        } 
      }
    }
  }

  private fun getPdfUriFromIntent(intent: Intent?): Uri? {
    if (intent == null) return null
    return when (intent.action) {
      Intent.ACTION_VIEW -> intent.data
      Intent.ACTION_SEND -> intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
      else -> null
    }
  }
}
