package dev.mache.player.ui.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import dev.mache.player.R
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

/** The Library tab. */
@Serializable
data object LibraryKey : NavKey

/** Search, opened as a page over the current tab. */
@Serializable
data object SearchKey : NavKey

/**
 * The bottom bar's tabs, in the order they show. [key] is the tab's own screen.
 * Home must stay first: [currentTab] depends on it.
 */
enum class Tab(val key: NavKey, @StringRes val label: Int, @DrawableRes val icon: Int) {
    Home(HomeKey, R.string.tab_home, R.drawable.ic_home),
    Subscriptions(SubscriptionsKey, R.string.tab_subscriptions, R.drawable.ic_subscriptions),
    Library(LibraryKey, R.string.tab_library, R.drawable.ic_video_library),
}

/** Switches to [tab], closing every page open over the old one. Home stays underneath. */
fun MutableList<NavKey>.selectTab(tab: Tab) {
    while (size > 1) goBack()
    if (tab != Tab.Home) add(tab.key)
}

/** The tab the user is in, also while a page such as Search is open over it. */
fun List<NavKey>.currentTab(): Tab =
    // Home is always in the stack, with at most one other tab over it. Home is also first in Tab,
    // so the last match is the other tab if there is one.
    Tab.entries.last { it.key in this }

/** Opens Search on top of the current screen. Does nothing if Search is already showing. */
fun MutableList<NavKey>.openSearch() {
    if (last() != SearchKey) add(SearchKey)
}

/** Closes the top screen. Home always stays: an empty stack has nothing to draw and crashes. */
fun MutableList<NavKey>.goBack() {
    // Not removeLast(): built against a recent SDK, it can crash on phones below Android 15.
    if (size > 1) removeAt(lastIndex)
}
