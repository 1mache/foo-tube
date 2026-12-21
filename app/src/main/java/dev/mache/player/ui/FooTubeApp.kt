package dev.mache.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.media3.common.Player
import dev.mache.player.ui.player.PlayerScreen
import dev.mache.player.ui.search.SearchScreen
import dev.mache.player.ui.search.SearchViewModel

/**
 * Root Composable: everything the user sees starts here.
 *
 * Step 3: two screens, search and the player, switched by [showPlayer]. Back on the player returns
 * to search and playback keeps going (SPEC "Navigation and playback UI").
 * ponytail: a boolean instead of a navigation library; step 4's shell picks the real one.
 *
 * @param player connection to the playback service; null until connected.
 * @param playerError why the current Video failed to load, if it did.
 * @param showPlayer true shows the player, false the search screen. Owned by the activity, so the
 *   notification tap can open the player.
 * @param onPlay a search result was tapped: play it and show the player.
 * @param onClosePlayer back was pressed on the player.
 */
@Composable
fun FooTubeApp(
    searchViewModel: SearchViewModel,
    player: Player? = null,
    playerError: String? = null,
    showPlayer: Boolean = false,
    onPlay: (videoId: String) -> Unit = {},
    onClosePlayer: () -> Unit = {},
) {
    MaterialTheme {
        // Surface paints the theme's background color; without it the window stays blank.
        Surface(modifier = Modifier.fillMaxSize()) {
            if (showPlayer) {
                BackHandler(onBack = onClosePlayer)
                PlayerScreen(player = player, error = playerError)
            } else {
                SearchScreen(viewModel = searchViewModel, onPlay = onPlay)
            }
        }
    }
}
