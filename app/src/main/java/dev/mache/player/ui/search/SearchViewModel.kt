package dev.mache.player.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.PageToken
import dev.mache.player.data.extractor.SearchSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Search screen logic: suggestions while typing, results on submit, more pages on scroll
 * (user stories 17–20). The screen only reads [query], [suggestions] and [state] and calls the
 * functions below; every decision lives here, where plain unit tests reach it.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class) // debounce, mapLatest
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val source: SearchSource,
) : ViewModel() {

    private val _query = MutableStateFlow("")

    /** The text in the search field. */
    val query: StateFlow<String> = _query.asStateFlow()

    /**
     * Completions for [query], fetched once typing pauses for [SUGGESTION_DELAY_MS].
     * debounce waits for the pause; mapLatest cancels a fetch still running when newer text
     * arrives, so a slow answer for "ca" can never overwrite the one for "cats".
     * WhileSubscribed: no fetching while nobody shows them (5 s grace survives a rotation).
     */
    val suggestions: StateFlow<List<String>> = _query
        .debounce(SUGGESTION_DELAY_MS)
        .mapLatest { text -> if (text.isBlank()) emptyList() else suggestionsOrNone(text) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)

    /** What the result area shows. */
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    // The query whose results are on screen (for retry and next pages), and where they continue.
    private var searchedQuery: String? = null
    private var nextPage: PageToken? = null
    private var loadJob: Job? = null

    /** The field's text changed. Only updates [query]; [suggestions] follow after the pause. */
    fun onQueryChange(query: String) {
        _query.value = query
    }

    /** Runs a search for [query] (submitted text or a tapped suggestion). Blank text is ignored. */
    fun search(query: String) {
        if (query.isBlank()) return
        _query.value = query
        searchedQuery = query
        loadFirstPage(query)
    }

    /**
     * Empties the field and the results, for a new search. Needed because this ViewModel lives as
     * long as the activity, so closing the search screen doesn't reset it.
     */
    fun clear() {
        loadJob?.cancel() // Or a slow search would put its results on the empty screen.
        _query.value = ""
        _state.value = SearchUiState.Idle
    }

    /** Runs the last search again, after it failed. */
    fun retry() {
        searchedQuery?.let(::loadFirstPage)
    }

    /**
     * Appends the next page. Does nothing without results, on the last page, or while a page is
     * already loading (the list asks again on every scroll near the end). Also the retry after a
     * failed page: it clears the error and tries again.
     */
    fun loadMore() {
        val current = _state.value as? SearchUiState.Results ?: return
        val query = searchedQuery ?: return
        val token = nextPage ?: return
        if (current.loadingMore) return

        _state.value = current.copy(loadingMore = true, loadMoreError = null)
        loadJob = viewModelScope.launch {
            _state.value = try {
                val page = source.nextPage(query, token)
                nextPage = page.next
                // Results shift between requests, so a Video can come again on a later page. Compose
                // crashes on a list with the same ID twice.
                val items = (current.items + page.items).distinctBy { it.id }
                SearchUiState.Results(items = items, canLoadMore = page.next != null)
            } catch (e: ExtractionError) {
                current.copy(loadingMore = false, loadMoreError = e)
            }
        }
    }

    /** Cancels whatever is loading first, so an older, slower search can't land on top of this one. */
    private fun loadFirstPage(query: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = SearchUiState.Loading
            _state.value = try {
                val page = source.search(query)
                nextPage = page.next
                if (page.items.isEmpty()) {
                    SearchUiState.Empty
                } else {
                    SearchUiState.Results(items = page.items, canLoadMore = page.next != null)
                }
            } catch (e: ExtractionError) {
                SearchUiState.Error(e)
            }
        }
    }

    /** Suggestions are a nicety: when they fail, show none instead of an error. */
    private suspend fun suggestionsOrNone(text: String): List<String> =
        try {
            source.suggestions(text)
        } catch (e: ExtractionError) {
            emptyList()
        }

    private companion object {
        /** Long enough to skip most keystrokes, short enough to feel instant. */
        const val SUGGESTION_DELAY_MS = 300L
    }
}
