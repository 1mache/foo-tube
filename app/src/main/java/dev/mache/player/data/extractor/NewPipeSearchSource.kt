package dev.mache.player.data.extractor

import org.schabi.newpipe.extractor.downloader.Downloader

/** [SearchSource] backed by NewPipe Extractor. */
class NewPipeSearchSource(downloader: Downloader) : SearchSource {
    override suspend fun search(query: String): SearchPage = TODO()
    override suspend fun nextPage(query: String, token: PageToken): SearchPage = TODO()
    override suspend fun suggestions(query: String): List<String> = TODO()
}
