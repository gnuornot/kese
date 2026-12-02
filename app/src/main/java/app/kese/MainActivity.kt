package app.kese

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import app.kese.core.designsystem.KeseTheme

class MainActivity : ComponentActivity() {

    /** Kese bildirimine dokunulunca Onay sekmesini açmak için. */
    private val openInbox = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openInbox.value = intent?.getBooleanExtra(EXTRA_OPEN_INBOX, false) == true
        setContent {
            KeseTheme {
                KeseApp(openInboxRequest = openInbox.value, onInboxOpened = { openInbox.value = false })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_INBOX, false)) openInbox.value = true
    }

    companion object {
        const val EXTRA_OPEN_INBOX = "open_inbox"
    }
}
