package dev.mache.player.domain.model

/**
 * One playable media file of a Video (see docs/CONTEXT.md "Stream").
 *
 * @property height Video height in pixels (720 for "720p"); null for audio-only Streams.
 * @property bitrate Average bitrate in kbps; 0 when the extractor doesn't know it.
 * @property mimeType Container type such as "video/mp4" or "audio/webm"; null if unknown.
 */
data class Stream(
    val url: String,
    val kind: Kind,
    val height: Int?,
    val bitrate: Int,
    val mimeType: String?,
) {
    enum class Kind {
        /** Picture only. Needs a separate audio Stream to play with sound. */
        VIDEO_ONLY,

        /** Sound only. */
        AUDIO_ONLY,

        /** Picture and sound in one file. The platform usually offers these only up to 360p. */
        MUXED,
    }
}
