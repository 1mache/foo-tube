package dev.mache.player.playback

import dev.mache.player.domain.model.Video
import java.time.Duration
import java.time.Instant

/**
 * The last few Videos looked up, so opening one again is instant. In memory only.
 *
 * Videos are dropped after [MAX_AGE], counted from the lookup, because their Stream links stop
 * working after a few hours.
 *
 * Holds only what the platform sent, never where playback stopped: that is History's job (step 6).
 *
 * @param now the current time; tests pass their own clock.
 */
internal class RecentVideos(private val now: () -> Instant) {

    private class Entry(val video: Video, val lookedUpAt: Instant)

    // accessOrder = true: reading an entry moves it to the end, so the first one is always the Video
    // opened longest ago. Java calls removeEldestEntry after every insert to ask if that one can go.
    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, Entry>) = size > MAX_VIDEOS
    }

    /** The Video with platform ID [id], or null if it isn't kept or is too old. */
    fun find(id: String): Video? =
        entries[id]?.takeIf { Duration.between(it.lookedUpAt, now()) < MAX_AGE }?.video

    /** Keeps [video], which was looked up just now. */
    fun add(video: Video) {
        entries[video.id] = Entry(video, now())
    }

    /** Drops the Video with platform ID [id], if it is kept. */
    fun remove(id: String) {
        entries.remove(id)
    }

    private companion object {
        const val MAX_VIDEOS = 5
        val MAX_AGE: Duration = Duration.ofHours(1)
    }
}
