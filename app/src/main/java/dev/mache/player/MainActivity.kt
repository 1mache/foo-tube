package dev.mache.player

import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import dev.mache.player.domain.StreamPreference
import dev.mache.player.playback.PlaybackResolver
import dev.mache.player.playback.PlaybackService
import dev.mache.player.playback.PlaybackState
import dev.mache.player.playback.changePreference
import dev.mache.player.playback.playVideo
import dev.mache.player.ui.FooTubeApp
import dev.mache.player.ui.player.WatchViewModel
import dev.mache.player.ui.search.SearchViewModel
import javax.inject.Inject

/**
 * The app's only activity (single-activity architecture). It hosts Compose, and connects to
 * [PlaybackService] while visible: screens get the resulting controller as a parameter.
 * It also decides whether the player or the app shell shows: the player is not in the back stack
 * (docs/adr/0002-navigation-3.md).
 *
 * @AndroidEntryPoint lets Hilt inject into this activity and the ViewModels it creates.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** The same one the service uses. Only read here, to know whether anything is loaded. */
    @Inject lateinit var resolver: PlaybackResolver

    // Compose state, so the UI redraws when the connection changes.
    private var controller by mutableStateOf<MediaController?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    // Activity-level, not rememberSaveable, so onNewIntent (notification tap) can flip it.
    // Saved in onSaveInstanceState so a rotation keeps the open screen.
    private var showPlayer by mutableStateOf(false)

    // Hilt builds it (with its SearchSource); it survives rotation, like every ViewModel.
    private val searchViewModel: SearchViewModel by viewModels()
    private val watchViewModel: WatchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status and navigation bars (the default from Android 15 on anyway).
        // Screens must pad for the bars themselves; the step 4 shell's Scaffold does that.
        //
        // Light bar icons (clock, battery) always, because the app is dark by default. Without this
        // they follow the phone's own theme and turn black on black when that is light.
        // ponytail: fixed to dark; step 12's theme setting must pick the style too.
        val darkBars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = darkBars, navigationBarStyle = darkBars)
        showPlayer = savedInstanceState?.getBoolean(KEY_SHOW_PLAYER) ?: intent.opensPlayer()
        setContent {
            val watchState by watchViewModel.state.collectAsStateWithLifecycle()
            val watchOptions by watchViewModel.options.collectAsStateWithLifecycle()
            FooTubeApp(
                searchViewModel = searchViewModel,
                player = controller,
                watchState = watchState,
                watchOptions = watchOptions,
                showPlayer = showPlayer,
                onPlay = ::play,
                onSelectQuality = { controller?.changePreference(StreamPreference(maxHeight = it)) },
                onSetAudioOnly = { audioOnly ->
                    watchViewModel.preferenceWithAudioOnly(audioOnly)?.let { controller?.changePreference(it) }
                },
                onClosePlayer = { showPlayer = false },
            )
        }
    }

    /** singleTop: a notification tap while the activity is open arrives here instead of onCreate. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.opensPlayer()) showPlayer = true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SHOW_PLAYER, showPlayer)
    }

    /**
     * Connect when visible, disconnect in [onStop], as the Media3 guide does:
     * https://developer.android.com/media/media3/session/connect-to-media-app
     * Disconnecting doesn't stop playback; the service keeps playing on its own.
     */
    override fun onStart() {
        super.onStart()
        // The service stopped while the app was away, or Android killed the app: nothing is loaded
        // and nothing will be, so the watch screen would show a spinner forever.
        if (resolver.state.value == PlaybackState.Idle) showPlayer = false
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller = it }
                    .onFailure { Log.e(TAG, "Could not connect to the playback service", it) }
            },
            ContextCompat.getMainExecutor(this),
        )
        controllerFuture = future
    }

    override fun onStop() {
        controller = null
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        super.onStop()
    }

    /**
     * Plays the tapped Video and shows the player.
     * ponytail: ignores taps before the service connects (a split second after launch).
     */
    private fun play(videoId: String) {
        val player = controller ?: return
        player.playVideo(videoId)
        showPlayer = true
    }

    private fun Intent.opensPlayer() = getBooleanExtra(EXTRA_OPEN_PLAYER, false)

    companion object {
        /** Intent extra: open on the player. Set by the media notification's tap intent. */
        const val EXTRA_OPEN_PLAYER = "dev.mache.player.OPEN_PLAYER"

        private const val TAG = "MainActivity"
        private const val KEY_SHOW_PLAYER = "show_player"
    }
}
