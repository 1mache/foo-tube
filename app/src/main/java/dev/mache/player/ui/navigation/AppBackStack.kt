package dev.mache.player.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** The Home tab: always the first screen in the back stack. */
@Serializable
data object HomeKey : NavKey

/** Search, opened as a page over the current tab. */
@Serializable
data object SearchKey : NavKey

/** Opens Search on top of the current screen. Does nothing if Search is already showing. */
fun MutableList<NavKey>.openSearch() {
    TODO("Step 4, feature 2")
}
