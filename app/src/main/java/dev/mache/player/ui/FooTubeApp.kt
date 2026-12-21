package dev.mache.player.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import dev.mache.player.ui.player.PlayerScreen
import dev.mache.player.ui.search.SearchViewModel

/**
 * Root Composable: everything the user sees starts here.
 *
 * Step 2: the only screen is the player. Step 4 replaces the body with the app shell
 * (custom theme, bottom navigation, top-bar search).
 *
 * @param player connection to the playback service; null until connected.
 * @param playerError why the current Video failed to load, if it did.
 */
@Composable
fun FooTubeApp(
    player: Player? = null,
    playerError: String? = null,
    searchViewModel: SearchViewModel? = null, // step 3 stub: wired in the feat commit
    onPlay: (videoId: String) -> Unit = {},
) {
    MaterialTheme {
        // Surface paints the theme's background color; without it the window stays blank.
        Surface(modifier = Modifier.fillMaxSize()) {
            PlayerScreen(player = player, error = playerError)
        }
    }
}
