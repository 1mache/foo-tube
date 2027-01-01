package dev.mache.player.ui

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.ui.search.FakeSearchSource
import dev.mache.player.ui.search.SearchViewModel
import dev.mache.player.ui.search.videoItem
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

    /** Also MainActivity's, so one instance lives through the whole test. Answers right away. */
    private val searchViewModel = SearchViewModel(
        FakeSearchSource(pages = mapOf("cats" to listOf(listOf(videoItem("1")))), latencyMs = 0),
    )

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

    @Test
    fun searchIconStartsACleanSearch() {
        startApp()
        openSearch()
        searchFor("cats")
        composeRule.onNodeWithText("Video 1").assertIsDisplayed()
        pressBack()

        openSearch()

        assertOnSearch()
        composeRule.onNodeWithText("Video 1").assertDoesNotExist()
    }

    /** Only the search icon starts over. Coming back from a Video keeps the results. */
    @Test
    fun closingThePlayerKeepsTheSearchResults() {
        startApp()
        openSearch()
        searchFor("cats")

        showPlayer = true
        composeRule.onNodeWithText("Loading player…").assertIsDisplayed()
        pressBack()

        composeRule.onNodeWithText("Video 1").assertIsDisplayed()
    }

    @Test
    fun subscriptionsTabOpensAndIsHighlighted() {
        startApp()
        tab("Home").assertIsSelected()

        tab("Subscriptions").performClick()

        assertOnSubscriptions()
        tab("Subscriptions").assertIsSelected()
        tab("Home").assertIsNotSelected()
    }

    @Test
    fun backOnSubscriptionsReturnsHome() {
        startApp()
        tab("Subscriptions").performClick()

        pressBack()

        assertOnHome()
        tab("Home").assertIsSelected()
    }

    @Test
    fun backOnSearchReturnsToTheTabItWasOpenedFrom() {
        startApp()
        tab("Subscriptions").performClick()
        openSearch()
        assertOnSearch()
        tab("Subscriptions").assertIsSelected()

        pressBack()

        assertOnSubscriptions()
    }

    @Test
    fun libraryTabOpensAndIsHighlighted() {
        startApp()

        tab("Library").performClick()

        assertOnLibrary()
        tab("Library").assertIsSelected()
        tab("Home").assertIsNotSelected()
    }

    /** User story 23: back from any tab goes to Home, not through the tabs visited before. */
    @Test
    fun backOnLibrarySkipsTheTabVisitedBefore() {
        startApp()
        tab("Subscriptions").performClick()
        tab("Library").performClick()

        pressBack()

        assertOnHome()
    }

    /** SPEC step 4: every tab is reachable, from every other tab. */
    @Test
    fun everyTabIsReachableFromTheOthers() {
        startApp()

        tab("Library").performClick()
        assertOnLibrary()
        tab("Subscriptions").performClick()
        assertOnSubscriptions()
        tab("Library").performClick()
        assertOnLibrary()
        tab("Home").performClick()
        assertOnHome()
        tab("Subscriptions").performClick()
        assertOnSubscriptions()
        tab("Home").performClick()
        assertOnHome()
    }

    @Test
    fun playerHidesTheBottomBar() {
        startApp()
        tab("Home").assertIsDisplayed()

        showPlayer = true

        tab("Home").assertDoesNotExist()
    }

    /** Android may kill the app in the background; reopening it must land on the same tab. */
    @Test
    fun openTabSurvivesTheAppBeingKilled() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { App() }
        tab("Subscriptions").performClick()
        assertOnSubscriptions()

        restoration.emulateSavedInstanceStateRestore()

        assertOnSubscriptions()
        tab("Subscriptions").assertIsSelected()
    }

    /** Same for a page over a tab: both must come back, so back still leads to the tab. */
    @Test
    fun searchOverLibrarySurvivesTheAppBeingKilled() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { App() }
        tab("Library").performClick()
        openSearch()
        assertOnSearch()

        restoration.emulateSavedInstanceStateRestore()

        assertOnSearch()
        pressBack()
        assertOnLibrary()
    }

    private fun startApp() = composeRule.setContent { App() }

    @Composable
    private fun App() = FooTubeApp(
        searchViewModel = searchViewModel,
        showPlayer = showPlayer,
        onClosePlayer = { showPlayer = false },
    )

    /** A tab in the bottom bar. Selectable tells it apart from the same word in the top bar. */
    private fun tab(name: String) = composeRule.onNode(hasText(name) and isSelectable())

    private fun openSearch() {
        composeRule.onNodeWithContentDescription("Search").performClick()
    }

    /** Types [query] and presses the keyboard's search key. */
    private fun searchFor(query: String) {
        composeRule.onNode(hasSetTextAction()).performTextInput(query)
        composeRule.onNode(hasSetTextAction()).performImeAction()
    }

    private fun pressBack() {
        composeRule.waitForIdle() // Let the last tap take effect first, as it would for a person.
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun assertOnHome() {
        composeRule.onNodeWithText("New Videos from your Subscriptions will show up here").assertIsDisplayed()
    }

    private fun assertOnSubscriptions() {
        composeRule.onNodeWithText("Channels you subscribe to will show up here").assertIsDisplayed()
    }

    private fun assertOnLibrary() {
        composeRule.onNodeWithText("Your History and Playlists will show up here").assertIsDisplayed()
    }

    /** The empty search field shows its hint. */
    private fun assertOnSearch() {
        composeRule.onNodeWithText("Search").assertIsDisplayed()
    }
}
