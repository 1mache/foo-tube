package dev.mache.player.ui.search

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Loading more while scrolling (user story 19), where the list on screen asks for the next page. */
@RunWith(AndroidJUnit4::class)
class SearchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    /** A page of repeats adds nothing, so the list doesn't grow. It must still ask for the page after. */
    @OptIn(ExperimentalTestApi::class) // waitUntilExactlyOneExists
    @Test
    fun aPageOfOnlyRepeatsDoesNotStopLoading() {
        val pages = listOf(listOf(videoItem("1")), listOf(videoItem("1")), listOf(videoItem("2")))
        val viewModel = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to pages)))
        composeRule.setContent { SearchScreen(viewModel, onPlay = {}, onBack = {}) }

        composeRule.runOnUiThread { viewModel.search("cats") }

        composeRule.waitUntilExactlyOneExists(hasText("Video 2"), timeoutMillis = 5_000)
    }
}
