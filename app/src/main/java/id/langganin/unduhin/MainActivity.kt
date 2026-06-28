package id.langganin.unduhin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.langganin.unduhin.data.settings.SettingsRepository
import id.langganin.unduhin.data.settings.ThemeMode
import id.langganin.unduhin.domain.extractor.PlatformDetector
import id.langganin.unduhin.ui.navigation.AppNavHost
import id.langganin.unduhin.ui.theme.UnduhinTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository

    // Holds a URL handed in via the Android share sheet / a tapped link.
    private val sharedUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        sharedUrl.value = extractIncomingUrl(intent)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val mode = settings?.themeMode ?: ThemeMode.SYSTEM
            val dynamic = settings?.dynamicColor ?: true
            val incoming by sharedUrl

            UnduhinTheme(themeMode = mode, dynamicColor = dynamic) {
                AppNavHost(initialUrl = incoming)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractIncomingUrl(intent)?.let { sharedUrl.value = it }
    }

    /** Pulls a downloadable link out of an ACTION_SEND or ACTION_VIEW intent. */
    private fun extractIncomingUrl(intent: Intent?): String? {
        intent ?: return null
        return when (intent.action) {
            Intent.ACTION_SEND -> PlatformDetector.extractFirstUrl(
                intent.getStringExtra(Intent.EXTRA_TEXT),
            )
            Intent.ACTION_VIEW -> intent.dataString
            else -> null
        }
    }
}
