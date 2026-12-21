package dev.mache.player.data.extractor

import dev.mache.player.domain.withoutShorts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem

/**
 * [SearchSource] backed by NewPipe Extractor.
 *
 * Calls [NewPipe.init] too, like [NewPipeVideoSource], so it works whichever one Hilt builds first.
 * Both hand in a downloader over the same shared OkHttp client, so the second call changes nothing
 * that matters.
 *
 * NewPipe imports stay inside this package (SPEC "Boundaries"); the rest of the app sees [SearchSource].
 */
class NewPipeSearchSource(downloader: Downloader) : SearchSource {

    init {
        NewPipe.init(downloader)
    }

    private val service = ServiceList.YouTube

    override suspend fun search(query: String): SearchPage = load {
        val info = SearchInfo.getInfo(service, queryHandler(query))
        toPage(info.relatedItems, info.nextPage)
    }

    override suspend fun nextPage(query: String, token: PageToken): SearchPage = load {
        val more = SearchInfo.getMoreItems(service, queryHandler(query), token.value as Page)
        toPage(more.items, more.nextPage)
    }

    override suspend fun suggestions(query: String): List<String> = load {
        service.suggestionExtractor.suggestionList(query)
    }

    /** The "videos" filter: Channels and Remote playlists don't come back, only Videos. */
    private fun queryHandler(query: String) =
        service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")

    /**
     * Keeps Video items only (a filter is a request, not a promise), drops Shorts (SPEC "Shorts filter"),
     * and wraps NewPipe's page in our opaque token. An invalid page means "no more pages".
     */
    private fun toPage(items: List<InfoItem>, next: Page?) = SearchPage(
        items = items.filterIsInstance<StreamInfoItem>()
            .map { it.toVideoItem(id = service.streamLHFactory.getId(it.url)) }
            .withoutShorts(),
        next = next?.takeIf { Page.isValid(it) }?.let(::PageToken),
    )

    /** NewPipe blocks on the network, so run on IO; any failure leaves as an [ExtractionError]. */
    private suspend fun <T> load(block: () -> T): T = withContext(Dispatchers.IO) {
        try {
            block()
        } catch (e: Exception) {
            throw e.toExtractionError()
        }
    }
}
