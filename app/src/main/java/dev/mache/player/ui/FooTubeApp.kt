package dev.mache.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import dev.mache.player.ui.player.WatchOptions
import dev.mache.player.ui.player.WatchScreen
import dev.mache.player.ui.player.WatchUiState
import dev.mache.player.ui.search.SearchViewModel
import dev.mache.player.ui.theme.FooTubeTheme

/**
 * Root Composable: everything the user sees starts here.
 *
 * Shows either the player or the [AppShell] with all other screens, switched by [showPlayer]. Back
 * on the player returns to the screen it was opened from, and playback keeps going (SPEC
 * "Navigation and playback UI"). The player is not in the shell's back stack because the
 * notification can open it from anywhere, and step 13 shrinks it to a bar over the tabs.
 *
 * @param player connection to the playback service; null until connected.
 * @param watchState what the watch screen shows around the player.
 * @param watchOptions how the Video plays, and what it can be changed to there.
 * @param showPlayer true shows the player, false the shell. Owned by the activity, so the
 *   notification tap can open the player.
 * @param onPlay a Video was tapped, or retried: play it and show the player.
 * @param onSelectQuality another quality was picked for the current Video.
 * @param onSetAudioOnly audio-only was switched on or off for the current Video.
 * @param onClosePlayer back was pressed on the player.
 */
@Composable
fun FooTubeApp(
    searchViewModel: SearchViewModel,
    player: Player? = null,
    watchState: WatchUiState = WatchUiState.Loading,
    watchOptions: WatchOptions = WatchOptions(),
    showPlayer: Boolean = false,
    onPlay: (videoId: String) -> Unit = {},
    onSelectQuality: (height: Int) -> Unit = {},
    onSetAudioOnly: (Boolean) -> Unit = {},
    onClosePlayer: () -> Unit = {},
) {
    // Keeps the shell's open screens and scroll positions while the player replaces it. Compose
    // forgets the state of anything it stops drawing, so back would land on Home.
    val shellState = rememberSaveableStateHolder()

    FooTubeTheme {
        // Surface paints the theme's background color; without it the window stays blank.
        Surface(modifier = Modifier.fillMaxSize()) {
            if (showPlayer) {
                BackHandler(onBack = onClosePlayer)
                WatchScreen(
                    state = watchState,
                    player = player,
                    onPlay = onPlay,
                    options = watchOptions,
                    onSelectQuality = onSelectQuality,
                    onSetAudioOnly = onSetAudioOnly,
                )
            } else {
                shellState.SaveableStateProvider(key = "shell") {
                    AppShell(searchViewModel = searchViewModel, onPlay = onPlay)
                }
            }
        }
    }
}
