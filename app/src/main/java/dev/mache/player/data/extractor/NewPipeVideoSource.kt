package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Video
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.stream.StreamInfo

/**
 * [VideoSource] backed by NewPipe Extractor.
 * Create only one: [NewPipe.init] sets process-wide state, so the instance must be a singleton.
 */
class NewPipeVideoSource(downloader: Downloader) : VideoSource {

    init {
        NewPipe.init(downloader)
    }

    private val service = ServiceList.YouTube

    /**
     * Loads on [Dispatchers.IO] because NewPipe makes blocking network calls.
     * Every failure is rethrown as an [ExtractionError].
     */
    override suspend fun getVideo(id: String): Video = withContext(Dispatchers.IO) {
        try {
            StreamInfo.getInfo(service, service.streamLHFactory.getUrl(id)).toVideo()
        } catch (e: Exception) {
            throw e.toExtractionError()
        }
    }
}
