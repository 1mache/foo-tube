package dev.mache.player.ui.player

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player as MediaPlayer
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.material3.Player
import androidx.media3.ui.compose.material3.PlayerDefaults
import androidx.media3.ui.compose.material3.indicator.DurationText
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import coil3.compose.AsyncImage
import dev.mache.player.R

/** Finds the picture shown in audio-only mode in tests: it has no text to look for. */
const val ARTWORK_TAG = "artwork"

/**
 * The player, filling the space it is given: video with Media3's default Compose controls (play/pause, seek bar, time).
 * Tapping the video shows or hides the controls. The activity owns the connection to the playback
 * service and passes its result in.
 *
 * @param player the connected controller, or null while still connecting (shows a loading text).
 * @param fullScreen what the full-screen button next to the timeline shows and does.
 * @param audioOnly true shows the thumbnail at [thumbnailUrl], because there is no picture.
 */
// The Compose Player is marked "may change" by Media3; its full overload (shutter, controls) "experimental".
@OptIn(UnstableApi::class, ExperimentalApi::class)
@Composable
fun PlayerScreen(
    player: MediaPlayer?,
    fullScreen: FullScreen,
    modifier: Modifier = Modifier,
    audioOnly: Boolean = false,
    thumbnailUrl: String? = null,
) {
    Box(
        modifier = modifier.fillMaxSize().background(Color.Black).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            player == null -> Text(text = stringResource(R.string.player_loading), color = Color.White)
            else -> {
                // Media3 leaves showing the controls to the app; they start visible.
                val tapDescription = stringResource(R.string.player_toggle_controls)
                var showControls by rememberSaveable { mutableStateOf(true) }
                // "Shows pause" means it plays, or will once it has loaded enough.
                val isPlaying = !rememberPlayPauseButtonState(player).showPlay
                Player(
                    player = player,
                    modifier = Modifier
                        .fillMaxSize()
                        // Nobody touches the phone while watching, so it would turn its display off.
                        .then(if (isPlaying && !audioOnly) Modifier.keepScreenOn() else Modifier)
                        // No ripple: a flash over the whole video on every tap looks wrong.
                        .clickable(interactionSource = null, indication = null) { showControls = !showControls }
                        .semantics { contentDescription = tapDescription },
                    // The shutter covers the picture. In audio-only mode it is the thumbnail, so the
                    // last picture from before the switch doesn't stay frozen on screen.
                    //
                    // Otherwise there is none. The default black cover only lifts on a "first frame rendered" event,
                    // which a controller reconnecting mid-playback (screen back on, notification tap)
                    // never receives, so the video stayed covered. Before the first frame the surface
                    // is black anyway.
                    shutter = { if (audioOnly) Artwork(thumbnailUrl) },
                    showControls = showControls,
                    bottomControls = { player, visible ->
                        PlayerDefaults.BottomControls(
                            player = player,
                            visible = visible,
                            // Our own content replaces the total time, so it is added back here.
                            right = {
                                DurationText(it, Modifier.padding(start = 8.dp))
                                FullScreenButton(fullScreen)
                            },
                        )
                    },
                )
            }
        }
    }
}

/** Enters or leaves full screen. */
@Composable
private fun FullScreenButton(fullScreen: FullScreen) {
    IconButton(onClick = fullScreen.toggle) {
        Icon(
            painter = painterResource(if (fullScreen.isActive) R.drawable.ic_fullscreen_exit else R.drawable.ic_fullscreen),
            contentDescription = stringResource(if (fullScreen.isActive) R.string.full_screen_leave else R.string.full_screen),
            tint = Color.White, // Over the picture, whatever the theme.
        )
    }
}

/** The Video's thumbnail on black, filling the player. */
@Composable
private fun Artwork(url: String?) {
    AsyncImage(
        model = url,
        contentDescription = null, // Decoration: it says nothing the title doesn't.
        modifier = Modifier.fillMaxSize().background(Color.Black).testTag(ARTWORK_TAG),
    )
}
