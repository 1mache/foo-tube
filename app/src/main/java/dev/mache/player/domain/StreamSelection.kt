package dev.mache.player.domain

import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Stream.Kind.AUDIO_ONLY
import dev.mache.player.domain.model.Stream.Kind.MUXED
import dev.mache.player.domain.model.Stream.Kind.VIDEO_ONLY

/**
 * What the viewer wants to play.
 *
 * @property maxHeight Preferred maximum video height in pixels (e.g. 720 for 720p).
 * @property audioOnly True to fetch sound only, e.g. for music and podcasts.
 */
data class StreamPreference(
    val maxHeight: Int,
    val audioOnly: Boolean = false,
)

/**
 * The Streams to hand to the player.
 * [audio] is set together with a video-only [video], or alone in audio-only mode.
 * A muxed [video] carries its own sound, so [audio] is null then.
 */
data class SelectedStreams(
    val video: Stream?,
    val audio: Stream?,
)

/** The heights the viewer can choose from, highest first. */
fun availableHeights(streams: List<Stream>): List<Int> = TODO("step 5, feature 4")

/** What to play the next Video with, after one played with [current]. */
fun preferenceForNextVideo(current: StreamPreference): StreamPreference = TODO("step 5, feature 4")

/** Thrown when a Video has no Stream that can play under the given preference. */
class NoPlayableStreamException(message: String) : Exception(message)

/**
 * Picks the best Streams for [preference] (SPEC "Stream selection").
 *
 * - Highest resolution at or below [StreamPreference.maxHeight]; if none, the lowest available,
 *   so playback still starts.
 * - Video-only plus the highest-bitrate audio wins over muxed at the same resolution
 *   (muxed files usually stop at 360p).
 * - Audio-only: just the highest-bitrate audio Stream.
 * - Only original audio counts, never a dub, even when a dub is all there is.
 *
 * @throws NoPlayableStreamException when nothing playable is left.
 */
fun selectStreams(streams: List<Stream>, preference: StreamPreference): SelectedStreams {
    val bestAudio = streams.filter { it.kind == AUDIO_ONLY && it.isOriginalAudio }.maxByOrNull { it.bitrate }

    if (preference.audioOnly) {
        if (bestAudio == null) throw NoPlayableStreamException("No audio Stream available")
        return SelectedStreams(video = null, audio = bestAudio)
    }

    // A video-only Stream is silent, so it only counts when there is audio to pair it with.
    val candidates = streams.filter { it.kind == MUXED || (it.kind == VIDEO_ONLY && bestAudio != null) }
    if (candidates.isEmpty()) throw NoPlayableStreamException("No playable Stream available")

    // Best first: higher resolution, then video-only over muxed, then higher bitrate.
    val ranked = candidates.sortedWith(
        compareByDescending<Stream> { it.height ?: 0 }
            .thenBy { it.kind != VIDEO_ONLY }
            .thenByDescending { it.bitrate },
    )
    val video = ranked.firstOrNull { (it.height ?: 0) <= preference.maxHeight }
        ?: ranked.first { it.height == ranked.last().height } // Nothing fits: lowest resolution.

    return SelectedStreams(video = video, audio = if (video.kind == VIDEO_ONLY) bestAudio else null)
}
