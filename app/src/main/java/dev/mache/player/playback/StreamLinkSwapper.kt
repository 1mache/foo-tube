package dev.mache.player.playback

import dev.mache.player.data.extractor.VideoSource

/**
 * Finds a working link when the platform refuses the one a Stream is playing from
 * (docs/bugs/stream-links-403.md). Looking the Video up again gives new links to the same files.
 *
 * Adapted from Flow, Copyright (C) 2025-2026 A-EDev, GPL-3.0; rewritten smaller for this app in 2026-12:
 * https://github.com/Flow-Tube/Flow/blob/59398518a648a69a582bc29d236fc75fda755a65/app/src/main/java/io/github/aedev/flow/player/datasource/RefusedStreamSwapper.kt
 * https://github.com/Flow-Tube/Flow/blob/59398518a648a69a582bc29d236fc75fda755a65/app/src/main/java/io/github/aedev/flow/player/datasource/StreamSwapTable.kt
 *
 * @param timeoutMs how long a download may wait for new links before giving up.
 */
internal class StreamLinkSwapper(
    private val videoSource: VideoSource,
    private val timeoutMs: Long = 15_000,
) {
    /** Remembers which Video the links of [playback] belong to. Links never registered are never swapped. */
    fun register(playback: ResolvedPlayback): Unit = TODO()

    /** The link that now serves the file behind [originalUrl]: its latest replacement, or itself. */
    fun currentUrl(originalUrl: String): String = TODO()

    /**
     * Gets a new link for the same file after the platform refused [refusedUrl]. Blocks while the
     * Video is looked up, so call it from a download thread only.
     *
     * @param originalUrl the link the player knows, as passed to [register].
     * @return the new link, or null if there is none and the refusal should reach the player.
     * @throws java.io.InterruptedIOException when the player cancels the download meanwhile.
     */
    fun replace(originalUrl: String, refusedUrl: String): String? = TODO()
}
