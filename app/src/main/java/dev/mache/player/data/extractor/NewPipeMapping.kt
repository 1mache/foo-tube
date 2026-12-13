package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Video
import org.schabi.newpipe.extractor.stream.StreamInfo

internal fun StreamInfo.toVideo(): Video = TODO()

internal fun Throwable.toExtractionError(): ExtractionError = TODO()
