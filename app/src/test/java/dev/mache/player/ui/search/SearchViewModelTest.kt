package dev.mache.player.ui.search

import app.cash.turbine.test
import dev.mache.player.MainDispatcherRule
import dev.mache.player.data.extractor.ExtractionError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * SPEC step 3 and user stories 17–20: search, suggestions while typing, load more on scroll,
 * clear loading/empty/error states with retry.
 *
 * Behavior chosen where the SPEC is silent (step 3 plan):
 * - suggestions are fetched 300 ms after the last keystroke, only for the latest text;
 * - a search runs on submit only, never while typing;
 * - a failed load-more keeps the results shown and offers retry in a footer.
 *
 * The fake answers after 100 ms of virtual time, so states in between are observable.
 */
@OptIn(ExperimentalCoroutinesApi::class) // advanceTimeBy / advanceUntilIdle: virtual-time controls
class SearchViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val page1 = listOf(videoItem("1"), videoItem("2"))
    private val page2 = listOf(videoItem("3"))

    // --- Initial state ---

    @Test
    fun `starts idle with an empty query and no suggestions`() = runTest {
        val vm = SearchViewModel(FakeSearchSource())

        assertEquals(SearchUiState.Idle, vm.state.value)
        assertEquals("", vm.query.value)
        assertEquals(emptyList<String>(), vm.suggestions.value)
    }

    // --- Clearing ---

    @Test
    fun `clear empties the query and the results`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1))))
        vm.search("cats")
        advanceUntilIdle()
        assertTrue(vm.state.value is SearchUiState.Results)

        vm.clear()

        assertEquals("", vm.query.value)
        assertEquals(SearchUiState.Idle, vm.state.value)
    }

    @Test
    fun `clear stops a search still loading, so old results can't show up late`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1))))
        vm.search("cats")
        assertEquals(SearchUiState.Loading, vm.state.value)

        vm.clear()
        advanceUntilIdle()

        assertEquals(SearchUiState.Idle, vm.state.value)
    }

    // --- Suggestions ---

    @Test
    fun `typing updates the query`() = runTest {
        val vm = SearchViewModel(FakeSearchSource())

        vm.onQueryChange("cat")

        assertEquals("cat", vm.query.value)
    }

    @Test
    fun `suggestions arrive after the typing pauses, only for the last text`() = runTest {
        val source = FakeSearchSource(suggestionsByQuery = mapOf("cats" to listOf("cats funny", "cats sleeping")))
        val vm = SearchViewModel(source)
        backgroundCollect(vm)

        vm.onQueryChange("c")
        advanceTimeBy(100)
        vm.onQueryChange("ca")
        advanceTimeBy(100)
        vm.onQueryChange("cats")
        advanceUntilIdle()

        assertEquals(listOf("cats"), source.suggestionRequests)
        assertEquals(listOf("cats funny", "cats sleeping"), vm.suggestions.value)
    }

    @Test
    fun `no suggestions are fetched before the pause is over`() = runTest {
        val source = FakeSearchSource()
        val vm = SearchViewModel(source)
        backgroundCollect(vm)

        vm.onQueryChange("cats")
        advanceTimeBy(299)

        assertEquals(emptyList<String>(), source.suggestionRequests)
    }

    @Test
    fun `a blank query clears suggestions without asking the source`() = runTest {
        val source = FakeSearchSource(suggestionsByQuery = mapOf("cats" to listOf("cats funny")))
        val vm = SearchViewModel(source)
        backgroundCollect(vm)
        vm.onQueryChange("cats")
        advanceUntilIdle()

        vm.onQueryChange("  ")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), vm.suggestions.value)
        assertEquals(listOf("cats"), source.suggestionRequests)
    }

    @Test
    fun `a failed suggestion fetch shows no suggestions instead of an error`() = runTest {
        val source = FakeSearchSource().apply { suggestionError = ExtractionError.Network() }
        val vm = SearchViewModel(source)
        backgroundCollect(vm)

        vm.onQueryChange("cats")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), vm.suggestions.value)
        assertEquals(SearchUiState.Idle, vm.state.value)
    }

    @Test
    fun `typing alone never starts a search`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1))))
        backgroundCollect(vm)

        vm.onQueryChange("cats")
        advanceUntilIdle()

        assertEquals(SearchUiState.Idle, vm.state.value)
    }

    // --- Search ---

    @Test
    fun `search goes from loading to results`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1))))

        vm.state.test {
            assertEquals(SearchUiState.Idle, awaitItem())

            vm.search("cats")

            assertEquals(SearchUiState.Loading, awaitItem())
            assertEquals(SearchUiState.Results(page1, canLoadMore = false), awaitItem())
        }
    }

    @Test
    fun `searching a suggestion puts it in the query`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats funny" to listOf(page1))))

        vm.search("cats funny")
        advanceUntilIdle()

        assertEquals("cats funny", vm.query.value)
    }

    @Test
    fun `search with no results is empty`() = runTest {
        val vm = SearchViewModel(FakeSearchSource())

        vm.search("zzzz")
        advanceUntilIdle()

        assertEquals(SearchUiState.Empty, vm.state.value)
    }

    @Test
    fun `a blank search does nothing`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("  " to listOf(page1))))

        vm.search("  ")
        advanceUntilIdle()

        assertEquals(SearchUiState.Idle, vm.state.value)
    }

    @Test
    fun `a failed search shows the error kind`() = runTest {
        val source = FakeSearchSource().apply { searchError = ExtractionError.Network() }
        val vm = SearchViewModel(source)

        vm.search("cats")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state is SearchUiState.Error && state.error is ExtractionError.Network)
    }

    @Test
    fun `retry after a failed search loads the results`() = runTest {
        val source = FakeSearchSource(pages = mapOf("cats" to listOf(page1))).apply {
            searchError = ExtractionError.Network()
        }
        val vm = SearchViewModel(source)
        vm.search("cats")
        advanceUntilIdle()

        source.searchError = null
        vm.retry()
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page1, canLoadMore = false), vm.state.value)
    }

    @Test
    fun `a new search replaces the previous results`() = runTest {
        val source = FakeSearchSource(pages = mapOf("cats" to listOf(page1), "dogs" to listOf(page2)))
        val vm = SearchViewModel(source)
        vm.search("cats")
        advanceUntilIdle()

        vm.search("dogs")
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page2, canLoadMore = false), vm.state.value)
    }

    @Test
    fun `a new search started while one is loading wins`() = runTest {
        val source = FakeSearchSource(pages = mapOf("cats" to listOf(page1), "dogs" to listOf(page2)))
        val vm = SearchViewModel(source)

        vm.search("cats")
        advanceTimeBy(50)
        vm.search("dogs")
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page2, canLoadMore = false), vm.state.value)
    }

    // --- Load more ---

    @Test
    fun `results say when another page exists`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1, page2))))

        vm.search("cats")
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page1, canLoadMore = true), vm.state.value)
    }

    @Test
    fun `load more appends the next page`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1, page2))))
        vm.search("cats")
        advanceUntilIdle()

        vm.state.test {
            assertEquals(SearchUiState.Results(page1, canLoadMore = true), awaitItem())

            vm.loadMore()

            assertEquals(SearchUiState.Results(page1, canLoadMore = true, loadingMore = true), awaitItem())
            assertEquals(SearchUiState.Results(page1 + page2, canLoadMore = false), awaitItem())
        }
    }

    @Test
    fun `load more on the last page does nothing`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1))))
        vm.search("cats")
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page1, canLoadMore = false), vm.state.value)
    }

    @Test
    fun `load more while a page is already loading does not load it twice`() = runTest {
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1, page2))))
        vm.search("cats")
        advanceUntilIdle()

        vm.loadMore()
        vm.loadMore()
        advanceUntilIdle()

        assertEquals(SearchUiState.Results(page1 + page2, canLoadMore = false), vm.state.value)
    }

    @Test
    fun `a failed load more keeps the results and shows the error`() = runTest {
        val source = FakeSearchSource(pages = mapOf("cats" to listOf(page1, page2)))
        val vm = SearchViewModel(source)
        vm.search("cats")
        advanceUntilIdle()

        source.nextPageError = ExtractionError.Network()
        vm.loadMore()
        advanceUntilIdle()

        val state = vm.state.value as SearchUiState.Results
        assertEquals(page1, state.items)
        assertTrue(state.canLoadMore)
        assertFalse(state.loadingMore)
        assertTrue(state.loadMoreError is ExtractionError.Network)
    }

    @Test
    fun `load more after a failure retries and clears the error`() = runTest {
        val source = FakeSearchSource(pages = mapOf("cats" to listOf(page1, page2)))
        val vm = SearchViewModel(source)
        vm.search("cats")
        advanceUntilIdle()
        source.nextPageError = ExtractionError.Network()
        vm.loadMore()
        advanceUntilIdle()

        source.nextPageError = null
        vm.loadMore()
        advanceUntilIdle()

        val state = vm.state.value as SearchUiState.Results
        assertEquals(page1 + page2, state.items)
        assertNull(state.loadMoreError)
    }

    /**
     * Keeps a collector on the suggestions flow for the whole test, as the screen would.
     * Needed if the ViewModel only computes suggestions while someone watches them.
     */
    private fun TestScope.backgroundCollect(vm: SearchViewModel) {
        backgroundScope.launch(mainDispatcher.testDispatcher) { vm.suggestions.collect {} }
    }

    /** Results shift between requests. Compose crashes on a list with the same Video twice. */
    @Test
    fun `a Video repeated on the next page is listed once`() = runTest {
        val nextPage = listOf(videoItem("2"), videoItem("3"))
        val vm = SearchViewModel(FakeSearchSource(pages = mapOf("cats" to listOf(page1, nextPage))))
        vm.search("cats")
        advanceUntilIdle()

        vm.loadMore()
        advanceUntilIdle()

        assertEquals(listOf("1", "2", "3"), (vm.state.value as SearchUiState.Results).items.map { it.id })
    }
}
