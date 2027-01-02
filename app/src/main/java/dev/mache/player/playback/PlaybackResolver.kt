package dev.mache.player.playback

import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.SelectedStreams
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.selectStreams
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/** A Video ready to play: its details (for the notification) and the Streams picked for it. */
data class ResolvedPlayback(
    val video: Video,
    val streams: SelectedStreams,
)

/**
 * Turns a Video ID into what the player needs. Lives on the service side so background playback,
 * the queue and notification next/previous can resolve Videos with no screen open.
 *
 * One instance is shared with the watch screen, which shows [state]. Use it from the main thread only.
 */
class PlaybackResolver(
    private val videoSource: VideoSource,
    private val preference: StreamPreference = DEFAULT_PREFERENCE,
    private val now: () -> Instant = Instant::now,
) {
    private val _state = MutableStateFlow<PlaybackState>(PlaybackState.Idle)

    /** The last Video asked for: loading, playing or failed. The watch screen shows this. */
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    // Counts requests. A lookup may only publish its result while its own number is still the latest.
    private var latestRequest = 0

    /**
     * The service stopped: back to [PlaybackState.Idle]. A failure stays, because after one nothing
     * plays and the service stops as soon as the user leaves the app. Coming back, e.g. from turning
     * Wi-Fi on, must still show the message and its retry.
     */
    fun clear() {
        latestRequest++ // Or a lookup still running would publish its result afterwards.
        if (_state.value !is PlaybackState.Failed) _state.value = PlaybackState.Idle
    }

    /**
     * Loads the Video with platform ID [videoId] and picks its Streams for the preference.
     * Called right before a Video plays, so Stream URLs (which expire after hours) are fresh.
     *
     * @throws dev.mache.player.data.extractor.ExtractionError when loading fails.
     * @throws dev.mache.player.domain.NoPlayableStreamException when no Stream can play.
     */
    suspend fun resolve(videoId: String): ResolvedPlayback {
        val request = ++latestRequest
        _state.value = PlaybackState.Loading(videoId)
        try {
            val video = videoSource.getVideo(videoId)
            val playback = ResolvedPlayback(video, selectStreams(video.streams, preference))
            if (request == latestRequest) _state.value = PlaybackState.Ready(playback)
            return playback
        } catch (e: CancellationException) {
            throw e // The service stopped, nothing went wrong with the Video.
        } catch (e: Exception) {
            if (request == latestRequest) _state.value = PlaybackState.Failed(videoId, e)
            throw e
        }
    }

    companion object {
        /** Until settings exist (step 12): 720p, video and sound. */
        val DEFAULT_PREFERENCE = StreamPreference(maxHeight = 720)
    }
}
