package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Video

/**
 * Where Video details come from. The app depends on this interface, never on NewPipe directly,
 * so the extractor can be swapped (e.g. for a Piped/Invidious fallback) and faked in tests.
 */
interface VideoSource {
    /**
     * Loads the full details and Streams of the Video with platform ID [id].
     * @throws ExtractionError when loading fails, already mapped to one of its four kinds.
     */
    suspend fun getVideo(id: String): Video
}

/**
 * Why loading failed, in terms the UI can show (user story 12). Sealed, so a `when` over it
 * must handle every kind. The original library error is kept as [cause] for logs.
 */
sealed class ExtractionError(message: String?, cause: Throwable?) : Exception(message, cause) {
    /** Removed, private, geo-blocked or otherwise not viewable. */
    class Unavailable(cause: Throwable? = null) : ExtractionError("Video unavailable", cause)
    /** Needs a signed-in, age-verified account (see SPEC "Further Notes"). */
    class AgeRestricted(cause: Throwable? = null) : ExtractionError("Video is age-restricted", cause)
    /** No connection, timeout, or the platform blocking requests for now: retry later. */
    class Network(cause: Throwable? = null) : ExtractionError("Network error", cause)
    /** Anything else, usually the platform changed its pages and the extractor needs a bump. */
    class Unknown(cause: Throwable? = null) : ExtractionError("Unknown extraction error", cause)
}
