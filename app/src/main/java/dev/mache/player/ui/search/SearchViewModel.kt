package dev.mache.player.ui.search

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mache.player.data.extractor.SearchSource
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Search screen logic: suggestions while typing, results, pagination. */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val source: SearchSource,
) : ViewModel() {
    val query: StateFlow<String> get() = TODO()
    val suggestions: StateFlow<List<String>> get() = TODO()
    val state: StateFlow<SearchUiState> get() = TODO()

    fun onQueryChange(query: String): Unit = TODO()
    fun search(query: String): Unit = TODO()
    fun retry(): Unit = TODO()
    fun loadMore(): Unit = TODO()
}
