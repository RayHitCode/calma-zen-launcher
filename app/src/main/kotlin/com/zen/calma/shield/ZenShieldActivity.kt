package com.zen.calma.shield

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zen.calma.MainActivity
import com.zen.calma.audio.ZenSoundEngine
import com.zen.calma.data.FocusTrackerPreferences
import com.zen.calma.data.ZenPreferences
import com.zen.calma.domain.WinnerQuotes
import com.zen.calma.domain.ZenBackgroundMotion
import com.zen.calma.ui.components.BreathingAura
import com.zen.calma.ui.components.ZenAnimatedBackground
import com.zen.calma.ui.theme.CalmaTheme
import java.time.LocalDate

class ZenShieldActivity : ComponentActivity() {

  private var blockedAppName by mutableStateOf("Esta app")
  private var isPreview by mutableStateOf(false)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    readExtras(intent)

    val preferences = ZenPreferences.getInstance(applicationContext)
    val trackerPrefs = FocusTrackerPreferences.getInstance(applicationContext)
    val soundEngine = ZenSoundEngine.getInstance(applicationContext)

    setContent {
      val settings by preferences.settings.collectAsState()
      val tracker by trackerPrefs.state.collectAsState()
      val winnerQuote = remember(blockedAppName, tracker.quoteOffset) {
        WinnerQuotes.quoteForDay(LocalDate.now(), tracker.quoteOffset + blockedAppName.hashCode())
      }

      LaunchedEffect(blockedAppName) {
        soundEngine.playZenChime(settings.calmTouchSoundsEnabled)
      }

      CalmaTheme(themeMode = settings.themeMode) {
        BackHandler {
          returnToCalma()
        }

        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          ZenShieldContent(
            appName = blockedAppName,
            dailyOneThing = tracker.dailyOneThing,
            winnerQuote = winnerQuote,
            backgroundMotion = settings.backgroundMotion,
            isPreview = isPreview,
            onReturnHome = {
              soundEngine.playWaterDrop(settings.calmTouchSoundsEnabled)
              returnToCalma()
            }
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    readExtras(intent)
  }

  private fun readExtras(source: Intent?) {
    blockedAppName = source?.getStringExtra(EXTRA_BLOCKED_APP_NAME)?.takeIf { it.isNotBlank() }
      ?: "Esta app"
    isPreview = source?.getBooleanExtra(EXTRA_IS_PREVIEW, false) ?: false
  }

  private fun returnToCalma() {
    if (isPreview) {
      finish()
      return
    }
    val homeIntent = Intent(this, MainActivity::class.java).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
    startActivity(homeIntent)
    finish()
  }

  companion object {
    const val EXTRA_BLOCKED_APP_NAME = "extra_blocked_app_name"
    const val EXTRA_IS_PREVIEW = "extra_is_preview"
  }
}

@Composable
private fun ZenShieldContent(
  appName: String,
  dailyOneThing: String,
  winnerQuote: String,
  backgroundMotion: ZenBackgroundMotion,
  isPreview: Boolean,
  onReturnHome: () -> Unit
) {
  Box(modifier = Modifier.fillMaxSize()) {
    ZenAnimatedBackground(motion = backgroundMotion)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 32.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      BreathingAura(size = 148.dp, showBreathCue = true)

      Spacer(modifier = Modifier.height(26.dp))

      Text(
        text = "$appName está en pausa",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "“$winnerQuote”",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
      )

      if (dailyOneThing.isNotBlank()) {
        Spacer(modifier = Modifier.height(22.dp))
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = "TU ÚNICO DOMINÓ DE HOY",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary
            )
            Text(
              text = dailyOneThing,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onBackground,
              textAlign = TextAlign.Center
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(32.dp))

      Button(
        onClick = onReturnHome,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary
        )
      ) {
        Text(
          text = if (isPreview) "Cerrar vista previa" else "Volver a mi enfoque",
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
        )
      }
    }
  }
}
