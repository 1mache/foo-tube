package dev.mache.player.playback

import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.SelectedStreams
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.selectStreams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A Video ready to play: its details (for the notification) and the Streams picked for it. */
data class ResolvedPlayback(
    val video: Video,
    val streams: SelectedStreams,
)

/**
 * Turns a Video ID into what the player needs. Lives on the service side so background playback,
 * the queue and notification next/previous can resolve Videos with no screen open.
 */
class PlaybackResolver(
    private val videoSource: VideoSource,
    private val preference: StreamPreference = DEFAULT_PREFERENCE,
) {
    /** What was last asked for, for the watch screen. */
    val state: StateFlow<PlaybackState> = MutableStateFlow(PlaybackState.Idle)

    /** Back to [PlaybackState.Idle]: the service stopped. */
    fun clear() {
        TODO("step 5, feature 1")
    }

    /**
     * Loads the Video with platform ID [videoId] and picks its Streams for the preference.
     * Called right before a Video plays, so Stream URLs (which expire after hours) are fresh.
     *
     * @throws dev.mache.player.data.extractor.ExtractionError when loading fails.
     * @throws dev.mache.player.domain.NoPlayableStreamException when no Stream can play.
     */
    suspend fun resolve(videoId: String): ResolvedPlayback {
        val video = videoSource.getVideo(videoId)
        return ResolvedPlayback(video, selectStreams(video.streams, preference))
    }

    companion object {
        /** Until settings exist (step 12): 720p, video and sound. */
        val DEFAULT_PREFERENCE = StreamPreference(maxHeight = 720)
    }
}
