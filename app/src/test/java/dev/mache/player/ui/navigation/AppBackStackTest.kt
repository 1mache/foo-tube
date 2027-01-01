package dev.mache.player.ui.navigation

import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Back stack rules (user story 23). The stack is a plain list whose last item is on screen, so
 * these need no Android and no Compose.
 */
class AppBackStackTest {

    private val stack = mutableListOf<NavKey>(HomeKey)

    @Test
    fun `search opens on top of the current screen`() {
        stack.openSearch()

        assertEquals(listOf(HomeKey, SearchKey), stack)
    }

    /** A fast double tap on the search icon must not need two back presses to undo. */
    @Test
    fun `opening search twice adds it once`() {
        stack.openSearch()
        stack.openSearch()

        assertEquals(listOf(HomeKey, SearchKey), stack)
    }

    @Test
    fun `back closes the top screen`() {
        stack.openSearch()

        stack.goBack()

        assertEquals(listOf(HomeKey), stack)
    }

    /** A fast double tap on the back arrow lands here: the second tap has only Home left. */
    @Test
    fun `back never removes Home`() {
        stack.goBack()

        assertEquals(listOf(HomeKey), stack)
    }

    @Test
    fun `a tab opens over Home`() {
        stack.selectTab(Tab.Subscriptions)

        assertEquals(listOf(HomeKey, SubscriptionsKey), stack)
    }

    @Test
    fun `selecting Home closes the other tab`() {
        stack.selectTab(Tab.Subscriptions)

        stack.selectTab(Tab.Home)

        assertEquals(listOf(HomeKey), stack)
    }

    @Test
    fun `selecting the current tab again closes the page over it`() {
        stack.selectTab(Tab.Subscriptions)
        stack.openSearch()

        stack.selectTab(Tab.Subscriptions)

        assertEquals(listOf(HomeKey, SubscriptionsKey), stack)
    }

    @Test
    fun `the app starts in the Home tab`() {
        assertEquals(Tab.Home, stack.currentTab())
    }

    @Test
    fun `search belongs to the tab it was opened from`() {
        stack.selectTab(Tab.Subscriptions)
        stack.openSearch()

        assertEquals(Tab.Subscriptions, stack.currentTab())
    }
}
