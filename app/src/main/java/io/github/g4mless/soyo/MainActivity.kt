package io.github.g4mless.soyo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import io.github.g4mless.soyo.ui.BrowserScreen
import io.github.g4mless.soyo.ui.theme.SoyoTheme

class MainActivity : ComponentActivity() {

    /** URL delivered by an external VIEW / WEB_SEARCH intent, if any. */
    private val incomingUrl = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingUrl.value = extractUrl(intent)
        setContent {
            SoyoTheme {
                BrowserScreen(incomingUrl = incomingUrl.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUrl.value = extractUrl(intent)
    }

    private fun extractUrl(intent: Intent?): String? {
        if (intent == null) return null
        return when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_WEB_SEARCH -> intent.getStringExtra("query")
            else -> null
        }
    }
}
