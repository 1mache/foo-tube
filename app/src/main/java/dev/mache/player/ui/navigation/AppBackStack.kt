package dev.mache.player.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

// The back stack is the list of open screens: the last one shows, and back removes it. Each screen
// has a key. @Serializable lets Android save the list and reopen the same screens after it killed
// the app in the background.

/** The Home tab: always the first screen in the back stack. */
@Serializable
data object HomeKey : NavKey

/** The Subscriptions tab. */
@Serializable
data object SubscriptionsKey : NavKey

/** Search, opened as a page over the current tab. */
@Serializable
data object SearchKey : NavKey

/** The bottom bar's tabs, in the order they show. [key] is the tab's own screen. */
enum class Tab(val key: NavKey) {
    Home(HomeKey),
    Subscriptions(SubscriptionsKey),
}

/** Switches to [tab], closing every page open over the old one. Home stays underneath. */
fun MutableList<NavKey>.selectTab(tab: Tab) {
    TODO("Step 4, feature 3")
}

/** The tab the user is in, also while a page such as Search is open over it. */
fun List<NavKey>.currentTab(): Tab = TODO("Step 4, feature 3")

/** Opens Search on top of the current screen. Does nothing if Search is already showing. */
fun MutableList<NavKey>.openSearch() {
    if (last() != SearchKey) add(SearchKey)
}

/** Closes the top screen. Home always stays: an empty stack has nothing to draw and crashes. */
fun MutableList<NavKey>.goBack() {
    // Not removeLast(): built against a recent SDK, it can crash on phones below Android 15.
    if (size > 1) removeAt(lastIndex)
}
