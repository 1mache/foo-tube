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
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionError
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import dev.mache.player.playback.PlaybackService
import dev.mache.player.ui.FooTubeApp
import dev.mache.player.ui.search.SearchViewModel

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

    // Compose state, so the UI redraws when the connection or error changes.
    private var controller by mutableStateOf<MediaController?>(null)
    private var playerError by mutableStateOf<String?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    // Activity-level, not rememberSaveable, so onNewIntent (notification tap) can flip it.
    // Saved in onSaveInstanceState so a rotation keeps the open screen.
    private var showPlayer by mutableStateOf(false)

    // Hilt builds it (with its SearchSource); it survives rotation, like every ViewModel.
    private val searchViewModel: SearchViewModel by viewModels()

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
            FooTubeApp(
                searchViewModel = searchViewModel,
                player = controller,
                playerError = playerError,
                showPlayer = showPlayer,
                onPlay = ::play,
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
    @OptIn(UnstableApi::class) // Session errors (SessionError, Listener.onError) are a "may change" Media3 API.
    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token)
            .setListener(object : MediaController.Listener {
                override fun onError(controller: MediaController, sessionError: SessionError) {
                    playerError = sessionError.message
                }
            })
            .buildAsync()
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
     * Plays the tapped Video and shows the player. The MediaItem carries only the ID; the service
     * turns it into Stream URLs (PlaybackService.ResolvingCallback). Clears the last error, so a
     * failed Video doesn't keep its message over the next one.
     * ponytail: ignores taps before the service connects (a split second after launch).
     */
    private fun play(videoId: String) {
        val player = controller ?: return
        playerError = null
        player.setMediaItem(MediaItem.Builder().setMediaId(videoId).build())
        player.prepare()
        player.play()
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
