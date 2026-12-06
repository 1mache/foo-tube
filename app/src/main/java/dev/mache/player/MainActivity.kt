package dev.mache.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import dev.mache.player.ui.FooTubeApp

/**
 * The app's only activity (single-activity architecture). It hosts Compose and nothing else:
 * screens, navigation and state all live in Composables and ViewModels.
 *
 * @AndroidEntryPoint lets Hilt inject into this activity and the ViewModels it creates.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status and navigation bars (the default from Android 15 on anyway).
        // Screens must pad for the bars themselves; the step 4 shell's Scaffold does that.
        enableEdgeToEdge()
        setContent { FooTubeApp() }
    }
}
