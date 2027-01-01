package dev.mache.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.mache.player.R
import dev.mache.player.ui.components.Message
import dev.mache.player.ui.navigation.HomeKey
import dev.mache.player.ui.navigation.SearchKey
import dev.mache.player.ui.navigation.goBack
import dev.mache.player.ui.navigation.openSearch
import dev.mache.player.ui.search.SearchScreen
import dev.mache.player.ui.search.SearchViewModel

/**
 * Everything except the player: draws the screen on top of the back stack.
 * The rules for opening and closing screens are in ui/navigation/AppBackStack.kt.
 *
 * @param onPlay called with a Video's ID when its card is tapped.
 */
@Composable
fun AppShell(searchViewModel: SearchViewModel, onPlay: (videoId: String) -> Unit) {
    // Survives rotation, and Android killing the app in the background.
    val backStack = rememberNavBackStack(HomeKey)

    Scaffold { barsPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = backStack::goBack,
            // consumeWindowInsets tells the screens inside that the system bars are already padded
            // for. Without it SearchScreen pads for them again and leaves a gap.
            modifier = Modifier.fillMaxSize().padding(barsPadding).consumeWindowInsets(barsPadding),
            // Which screen to draw for each key.
            entryProvider = entryProvider {
                entry<HomeKey> {
                    // The bar belongs to the screen, not the Scaffold, so the two fade together.
                    // In the Scaffold it would vanish at once and the fading screen would jump.
                    Column {
                        TopBar(onSearch = backStack::openSearch)
                        // Placeholder until the Feed (step 9).
                        Message(stringResource(R.string.home_empty))
                    }
                }
                entry<SearchKey> {
                    SearchScreen(viewModel = searchViewModel, onPlay = onPlay, onBack = backStack::goBack)
                }
            },
        )
    }
}

/** The bar over a tab: its name, and the search icon (user story 22). */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental.
@Composable
private fun TopBar(onSearch: () -> Unit) {
    TopAppBar(
        title = { Text(stringResource(R.string.tab_home)) },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.open_search))
            }
        },
    )
}
