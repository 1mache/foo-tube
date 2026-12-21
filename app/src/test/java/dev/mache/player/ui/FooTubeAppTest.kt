package dev.mache.player.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.ui.search.FakeSearchSource
import dev.mache.player.ui.search.SearchViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI test, run on the JVM through Robolectric (no device needed).
 * Checks the app's root screen renders.
 *
 * Step 3: the root is the search screen (until step 4's shell), so the search field shows.
 */
@RunWith(AndroidJUnit4::class)
class FooTubeAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rootScreenShowsSearch() {
        composeRule.setContent { FooTubeApp(searchViewModel = SearchViewModel(FakeSearchSource())) }

        composeRule.onNodeWithText("Search").assertIsDisplayed()
    }
}
