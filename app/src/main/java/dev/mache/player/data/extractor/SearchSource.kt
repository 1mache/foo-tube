package dev.mache.player.data.extractor

import dev.mache.player.domain.model.VideoItem

/**
 * Where search results and suggestions come from. Same idea as [VideoSource]: the app sees this
 * interface, never NewPipe, so it can be faked in tests and swapped later.
 */
interface SearchSource {
    /**
     * First page of results for [query]. Never contains Shorts.
     * @throws ExtractionError when loading fails.
     */
    suspend fun search(query: String): SearchPage

    /**
     * The page after the one that returned [token], for the same [query].
     * @throws ExtractionError when loading fails.
     */
    suspend fun nextPage(query: String, token: PageToken): SearchPage

    /**
     * Completions for what the user has typed so far.
     * @throws ExtractionError when loading fails.
     */
    suspend fun suggestions(query: String): List<String>
}

/** One page of results. [next] is null on the last page. */
data class SearchPage(
    val items: List<VideoItem>,
    val next: PageToken?,
)

/**
 * Where the next page starts. Opaque on purpose: the NewPipe source keeps its own page object in
 * [value], so callers can pass a token back without ever seeing a NewPipe type (SPEC "Boundaries").
 */
class PageToken internal constructor(internal val value: Any)
