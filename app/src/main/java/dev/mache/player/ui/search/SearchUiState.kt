package dev.mache.player.ui.search

import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.model.VideoItem

/** What the search screen shows. Sealed, so the screen's `when` must handle every case. */
sealed interface SearchUiState {
    /** Nothing searched yet. */
    data object Idle : SearchUiState

    /** First page is loading. */
    data object Loading : SearchUiState

    /** The search found nothing. */
    data object Empty : SearchUiState

    /** The first page failed; [error] says why. Retry runs the search again. */
    data class Error(val error: ExtractionError) : SearchUiState

    /**
     * Results so far.
     * @property canLoadMore another page exists.
     * @property loadingMore the next page is loading.
     * @property loadMoreError the next page failed; the results stay, a footer offers retry.
     */
    data class Results(
        val items: List<VideoItem>,
        val canLoadMore: Boolean,
        val loadingMore: Boolean = false,
        val loadMoreError: ExtractionError? = null,
    ) : SearchUiState
}
