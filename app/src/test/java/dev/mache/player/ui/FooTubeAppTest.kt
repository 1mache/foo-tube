package dev.mache.player.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.ui.search.FakeSearchSource
import dev.mache.player.ui.search.SearchViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Moving around the app (user stories 5, 22 and 23), run on the JVM through Robolectric.
 * Uses a real (empty) activity, because the system back button belongs to the activity.
 */
@RunWith(AndroidJUnit4::class)
class FooTubeAppTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Stands in for MainActivity, which owns whether the player shows. */
    private var showPlayer by mutableStateOf(false)

    @Test
    fun opensOnHome() {
        startApp()

        assertOnHome()
    }

    @Test
    fun searchIconOpensSearch() {
        startApp()

        openSearch()

        assertOnSearch()
    }

    @Test
    fun systemBackOnSearchReturnsHome() {
        startApp()
        openSearch()

        pressBack()

        assertOnHome()
    }

    @Test
    fun backArrowOnSearchReturnsHome() {
        startApp()
        openSearch()

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertOnHome()
    }

    @Test
    fun backOnHomeLeavesTheApp() {
        startApp()
        assertOnHome()
        assertFalse(composeRule.activity.isFinishing)

        pressBack()

        assertTrue(composeRule.activity.isFinishing)
    }

    /** User story 5: back on the player returns to where the Video was tapped, not to Home. */
    @Test
    fun closingThePlayerReturnsToSearch() {
        startApp()
        openSearch()

        showPlayer = true
        composeRule.onNodeWithText("Loading player…").assertIsDisplayed()
        pressBack()

        assertOnSearch()
    }

    private fun startApp() = composeRule.setContent {
        FooTubeApp(
            searchViewModel = SearchViewModel(FakeSearchSource()),
            showPlayer = showPlayer,
            onClosePlayer = { showPlayer = false },
        )
    }

    private fun openSearch() {
        composeRule.onNodeWithContentDescription("Search").performClick()
    }

    private fun pressBack() {
        composeRule.waitForIdle() // Let the last tap take effect first, as it would for a person.
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun assertOnHome() {
        composeRule.onNodeWithText("New Videos from your Subscriptions will show up here").assertIsDisplayed()
    }

    /** The empty search field shows its hint. */
    private fun assertOnSearch() {
        composeRule.onNodeWithText("Search").assertIsDisplayed()
    }
}
