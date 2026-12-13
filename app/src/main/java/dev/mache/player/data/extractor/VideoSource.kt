package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Video

interface VideoSource {
    suspend fun getVideo(id: String): Video
}

sealed class ExtractionError(message: String?, cause: Throwable?) : Exception(message, cause) {
    class Unavailable(cause: Throwable? = null) : ExtractionError("Video unavailable", cause)
    class AgeRestricted(cause: Throwable? = null) : ExtractionError("Video is age-restricted", cause)
    class Network(cause: Throwable? = null) : ExtractionError("Network error", cause)
    class Unknown(cause: Throwable? = null) : ExtractionError("Unknown extraction error", cause)
}
