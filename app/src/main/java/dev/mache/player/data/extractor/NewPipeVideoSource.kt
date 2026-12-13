package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Video
import org.schabi.newpipe.extractor.downloader.Downloader

class NewPipeVideoSource(downloader: Downloader) : VideoSource {
    override suspend fun getVideo(id: String): Video = TODO()
}
