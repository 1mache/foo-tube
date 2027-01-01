package dev.mache.player.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import dev.mache.player.ui.navigation.LibraryKey
import dev.mache.player.ui.navigation.SearchKey
import dev.mache.player.ui.navigation.SubscriptionsKey
import dev.mache.player.ui.navigation.Tab
import dev.mache.player.ui.navigation.currentTab
import dev.mache.player.ui.navigation.goBack
import dev.mache.player.ui.navigation.openSearch
import dev.mache.player.ui.navigation.selectTab
import dev.mache.player.ui.search.SearchScreen
import dev.mache.player.ui.search.SearchViewModel

/** How long one screen fades into the next. Navigation 3's default is 700, which feels slow. */
private const val SCREEN_FADE_MS = 350

/**
 * Everything except the player: the bottom bar, and above it the screen on top of the back stack.
 * The rules for opening and closing screens are in ui/navigation/AppBackStack.kt.
 *
 * @param onPlay called with a Video's ID when its card is tapped.
 */
@Composable
fun AppShell(searchViewModel: SearchViewModel, onPlay: (videoId: String) -> Unit) {
    // Survives rotation, and Android killing the app in the background.
    val backStack = rememberNavBackStack(HomeKey)
    // The search icon always starts a new search. Coming back from the player doesn't pass through
    // here, so the results are still there then.
    val startSearch = {
        searchViewModel.clear()
        backStack.openSearch()
    }

    Scaffold(
        bottomBar = { BottomBar(selected = backStack.currentTab(), onSelect = backStack::selectTab) },
    ) { barsPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = backStack::goBack,
            // consumeWindowInsets tells the screens inside that the bars are already padded
            // for. Without it SearchScreen pads for them again and leaves a gap.
            modifier = Modifier.fillMaxSize().padding(barsPadding).consumeWindowInsets(barsPadding),
            transitionSpec = { screenFade() }, // Opening a screen.
            // Going back with the arrow or button. The back swipe keeps its own animation, which
            // follows the finger.
            popTransitionSpec = { screenFade() },
            // Which screen to draw for each key.
            entryProvider = entryProvider {
                entry<HomeKey> {
                    TabScreen(Tab.Home, onSearch = startSearch) {
                        // Placeholder until the Feed (step 9).
                        Message(stringResource(R.string.home_empty))
                    }
                }
                entry<SubscriptionsKey> {
                    TabScreen(Tab.Subscriptions, onSearch = startSearch) {
                        // Placeholder until the Channel list (step 8).
                        Message(stringResource(R.string.subscriptions_empty))
                    }
                }
                entry<LibraryKey> {
                    TabScreen(Tab.Library, onSearch = startSearch) {
                        // Placeholder until History and Playlists (step 6).
                        Message(stringResource(R.string.library_empty))
                    }
                }
                entry<SearchKey> {
                    SearchScreen(viewModel = searchViewModel, onPlay = onPlay, onBack = backStack::goBack)
                }
            },
        )
    }
}

/** The new screen fades in while the old one fades out. */
private fun screenFade(): ContentTransform =
    fadeIn(tween(SCREEN_FADE_MS)) togetherWith fadeOut(tween(SCREEN_FADE_MS))

/** The bottom bar: one button per [Tab], with the [selected] one highlighted (user story 22). */
@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                // No description: the label under the icon already says what it is.
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label)) },
            )
        }
    }
}

/**
 * A tab's own screen: the top bar with [content] under it. The top bar is here and not in the
 * Scaffold so the two fade together. In the Scaffold it would vanish at once when Search opens, and
 * the fading screen would jump.
 */
@Composable
private fun TabScreen(tab: Tab, onSearch: () -> Unit, content: @Composable () -> Unit) {
    Column {
        TopBar(title = stringResource(tab.label), onSearch = onSearch)
        content()
    }
}

/** The bar over a tab: its name, and the search icon (user story 22). */
@OptIn(ExperimentalMaterial3Api::class) // TopAppBar is still marked experimental.
@Composable
private fun TopBar(title: String, onSearch: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        actions = {
            IconButton(onClick = onSearch) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.open_search))
            }
        },
    )
}
