package dev.mache.player.ui.search

import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.PageToken
import dev.mache.player.data.extractor.SearchPage
import dev.mache.player.data.extractor.SearchSource
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.VideoItem
import kotlinx.coroutines.delay

/**
 * In-memory [SearchSource]. Each query has a list of pages; page N's token points to page N+1.
 * Set [searchError] / [nextPageError] / [suggestionError] to make the next calls fail.
 * Every call waits [latencyMs] of virtual time, so tests can see the loading states in between.
 */
class FakeSearchSource(
    private val pages: Map<String, List<List<VideoItem>>> = emptyMap(),
    private val suggestionsByQuery: Map<String, List<String>> = emptyMap(),
    private val latencyMs: Long = 100,
) : SearchSource {
    var searchError: ExtractionError? = null
    var nextPageError: ExtractionError? = null
    var suggestionError: ExtractionError? = null

    /** Queries suggestions were requested for, in order: checks the debounce. */
    val suggestionRequests = mutableListOf<String>()

    override suspend fun search(query: String): SearchPage {
        delay(latencyMs)
        searchError?.let { throw it }
        return page(query, 0)
    }

    override suspend fun nextPage(query: String, token: PageToken): SearchPage {
        delay(latencyMs)
        nextPageError?.let { throw it }
        return page(query, token.value as Int)
    }

    override suspend fun suggestions(query: String): List<String> {
        suggestionRequests += query
        delay(latencyMs)
        suggestionError?.let { throw it }
        return suggestionsByQuery[query].orEmpty()
    }

    private fun page(query: String, index: Int): SearchPage {
        val all = pages[query].orEmpty()
        val items = all.getOrElse(index) { emptyList() }
        val next = if (index + 1 < all.size) PageToken(index + 1) else null
        return SearchPage(items, next)
    }
}

/** A list item with just enough filled in to tell items apart. */
fun videoItem(id: String) = VideoItem(
    id = id,
    title = "Video $id",
    channel = Channel(url = "https://example.com/channel/c", name = "A Channel"),
    duration = null,
    viewCount = null,
    uploadDate = null,
    thumbnailUrl = null,
    isShort = false,
    isLive = false,
)
