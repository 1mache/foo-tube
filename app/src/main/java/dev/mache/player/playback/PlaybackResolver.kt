package dev.mache.player.playback

import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.DEFAULT_PREFERENCE
import dev.mache.player.domain.NoPlayableStreamException
import dev.mache.player.domain.SelectedStreams
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.canPlayAudioOnly
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.preferenceForNextVideo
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
    now: () -> Instant = Instant::now,
) {
    private val recentVideos = RecentVideos(now)

    // The last Video asked for, and what it was played with.
    private var lastVideoId: String? = null
    private var preference = DEFAULT_PREFERENCE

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
     * Loads the Video with platform ID [videoId] and picks its Streams.
     * Called right before a Video plays, so Stream URLs (which expire after hours) are fresh enough:
     * a Video opened within the last hour is not looked up again (see [RecentVideos]).
     *
     * @throws dev.mache.player.data.extractor.ExtractionError when loading fails.
     * @throws dev.mache.player.domain.NoPlayableStreamException when no Stream can play.
     * @throws CancellationException when another Video was asked for meanwhile.
     */
    suspend fun resolve(videoId: String): ResolvedPlayback {
        val request = ++latestRequest
        // The same Video again, e.g. after it broke down, keeps what the viewer picked for it.
        if (videoId != lastVideoId) preference = preferenceForNextVideo(preference)
        lastVideoId = videoId
        try {
            val keptVideo = recentVideos.find(videoId)
            val video = keptVideo ?: lookUp(videoId)
            // Looked up again, a Video may come without a separate sound. Play it with its picture then:
            // the error screen has no switch to turn audio-only off.
            if (!canPlayAudioOnly(video.streams)) preference = preference.copy(audioOnly = false)
            val playback = ResolvedPlayback(video, selectStreams(video.streams, preference))
            // Only once Streams were found, so retrying a Video without any asks the platform again.
            // Not for a kept one: adding it again would make its links look new.
            if (keptVideo == null) recentVideos.add(video)
            // Returning it would put this Video in the player under the newer one's details.
            if (request != latestRequest) throw CancellationException("A newer Video was asked for")
            _state.value = PlaybackState.Ready(playback, preference)
            return playback
        } catch (e: CancellationException) {
            throw e // The service stopped or a newer Video took over. Nothing went wrong with this one.
        } catch (e: Exception) {
            if (request == latestRequest) _state.value = PlaybackState.Failed(videoId, e)
            throw e
        }
    }

    /**
     * Picks the Streams for [newPreference] from the Video that is playing. Needs no lookup, because
     * the Video came with all of its Streams.
     *
     * @return what to play instead. Null if what plays should carry on as it is: nothing plays, the
     *   same Streams already do, or the Video has none for [newPreference].
     */
    fun changePreference(newPreference: StreamPreference): ResolvedPlayback? {
        val current = (_state.value as? PlaybackState.Ready)?.playback ?: return null
        val streams = try {
            selectStreams(current.video.streams, newPreference)
        } catch (e: NoPlayableStreamException) {
            return null
        }
        val changed = current.copy(streams = streams)
        preference = newPreference
        _state.value = PlaybackState.Ready(changed, newPreference)
        return changed.takeIf { it != current }
    }

    /**
     * Drops the kept copy of a Video, so opening it again looks it up. For when playback broke down:
     * the kept Stream links may be the reason.
     */
    fun forget(videoId: String) {
        recentVideos.remove(videoId)
    }

    /** Asks the platform, which takes a moment, so [state] says loading meanwhile. */
    private suspend fun lookUp(videoId: String): Video {
        _state.value = PlaybackState.Loading(videoId)
        return videoSource.getVideo(videoId)
    }
}
