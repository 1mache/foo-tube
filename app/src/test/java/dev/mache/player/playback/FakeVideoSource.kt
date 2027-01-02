package dev.mache.player.playback

import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.model.VideoItem
import kotlinx.coroutines.delay

/**
 * In-memory [VideoSource]. Unknown IDs fail as unavailable. Every call waits [latencyMs] of virtual
 * time, or the Video's own entry in [latencyById], so tests can see loading and make lookups overtake.
 */
class FakeVideoSource(
    vararg videos: Video,
    private val latencyMs: Long = 100,
    private val latencyById: Map<String, Long> = emptyMap(),
) : VideoSource {
    private val videosById = videos.associateBy { it.id }

    /** Set to make the next calls fail; null makes them work again. */
    var error: ExtractionError? = null

    /** Every ID looked up, in order: shows what came from a cache instead. */
    val lookups = mutableListOf<String>()

    override suspend fun getVideo(id: String): Video {
        lookups += id
        delay(latencyById[id] ?: latencyMs)
        error?.let { throw it }
        return videosById[id] ?: throw ExtractionError.Unavailable()
    }
}

/** One silent video Stream per height, plus sound: how the platform serves most Videos. */
fun streamsIn(vararg heights: Int): List<Stream> =
    heights.map { Stream("video-$it", Stream.Kind.VIDEO_ONLY, it, 2500, "video/mp4") } +
        Stream("audio", Stream.Kind.AUDIO_ONLY, null, 128, "audio/mp4")

/** Sound and picture in one file. */
val muxed = Stream("muxed", Stream.Kind.MUXED, 360, 500, "video/mp4")

/** A Video that can play, with just enough filled in to tell Videos apart. */
fun testVideo(
    id: String,
    description: String = "",
    related: List<VideoItem> = emptyList(),
    streams: List<Stream> = listOf(
        Stream("$id-video", Stream.Kind.VIDEO_ONLY, 720, 2500, "video/mp4"),
        Stream("$id-audio", Stream.Kind.AUDIO_ONLY, null, 128, "audio/mp4"),
    ),
) = Video(
    id = id,
    title = "Video $id",
    channel = Channel(url = "https://example.com/channel/c", name = "A Channel"),
    duration = null,
    viewCount = 1_234,
    uploadDate = null,
    description = description,
    thumbnailUrl = null,
    streams = streams,
    isShort = false,
    related = related,
)
