package dev.mache.player

import android.content.ComponentName
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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

/**
 * The app's only activity (single-activity architecture). It hosts Compose, and connects to
 * [PlaybackService] while visible: screens get the resulting controller as a parameter.
 *
 * @AndroidEntryPoint lets Hilt inject into this activity and the ViewModels it creates.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Compose state, so the UI redraws when the connection or error changes.
    private var controller by mutableStateOf<MediaController?>(null)
    private var playerError by mutableStateOf<String?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status and navigation bars (the default from Android 15 on anyway).
        // Screens must pad for the bars themselves; the step 4 shell's Scaffold does that.
        enableEdgeToEdge()
        setContent { FooTubeApp(player = controller, playerError = playerError) }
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
                    .onSuccess { controller = it.also(::playHardCodedVideoIfIdle) }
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
     * Step 2 only: starts the hard-coded Video. Skipped when the service already has one, e.g.
     * when the notification reopens the app mid-playback: restarting would lose the position.
     * Step 3 replaces this with playing a tapped search result.
     */
    private fun playHardCodedVideoIfIdle(player: MediaController) {
        if (player.currentMediaItem != null) return
        // The service turns this ID into Stream URLs (PlaybackService.ResolvingCallback).
        player.setMediaItem(MediaItem.Builder().setMediaId(HARD_CODED_VIDEO_ID).build())
        player.prepare()
        player.play()
    }

    private companion object {
        const val TAG = "MainActivity"

        /** Blender's "Big Buck Bunny": ~10 minutes, Creative Commons; long enough for a screen-off test. */
        const val HARD_CODED_VIDEO_ID = "aqz-KE-bpKQ"
    }
}
