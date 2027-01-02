package dev.mache.player.playback

import android.util.Log
import androidx.core.net.toUri
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.VideoSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.InterruptedIOException

/**
 * Which file a Stream link leads to. Links that agree on all three serve identical bytes, so a
 * download can move from one to the other at any position.
 *
 * @property itag the platform's number for the format (codec and quality).
 * @property lastModified when the file was encoded.
 * @property size in bytes; null if the link doesn't say.
 */
private data class StreamFile(val itag: String, val lastModified: String, val size: String?) {
    companion object {
        /** Reads the file's identity from [url], or null if the link doesn't tell. */
        fun of(url: String): StreamFile? {
            val uri = url.toUri()
            return StreamFile(
                itag = uri.getQueryParameter("itag") ?: return null,
                lastModified = uri.getQueryParameter("lmt") ?: return null,
                size = uri.getQueryParameter("clen"),
            )
        }
    }
}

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
    /** One playing Video: its newest links, and how many more lookups it may cost. */
    private class PlayingVideo(val id: String) {
        val newLinks = mutableMapOf<StreamFile, String>()
        var lookupsLeft = MAX_LOOKUPS
        var lookup: Deferred<Unit>? = null
    }

    // The player downloads picture and sound on separate threads, so every access is synchronized.
    // ponytail: never emptied while the service lives. A few KB per played Video, more after a swap
    // because every new link is kept. Cap it if long queues make that add up.
    private val videosByUrl = mutableMapOf<String, PlayingVideo>()

    // Lookups run in their own scope: NewPipe's network calls can't be cancelled, so a download has
    // to be able to walk away from one that is still running.
    private val lookupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Remembers which Video the links of [playback] belong to. Links never registered are never swapped.
     *
     * Another quality of a Video usually shares its audio link. Then the new links found so far stay,
     * and only the lookups start counting again.
     */
    @Synchronized
    fun register(playback: ResolvedPlayback) {
        val urls = listOfNotNull(playback.streams.video, playback.streams.audio).map { it.url }
        val video = urls.firstNotNullOfOrNull { videosByUrl[it] } ?: PlayingVideo(playback.video.id)
        video.lookupsLeft = MAX_LOOKUPS
        urls.forEach { videosByUrl[it] = video }
    }

    /** The link that now serves the file behind [originalUrl]: its latest replacement, or itself. */
    @Synchronized
    fun currentUrl(originalUrl: String): String =
        videosByUrl[originalUrl]?.newLinks?.get(StreamFile.of(originalUrl)) ?: originalUrl

    /**
     * Gets a new link for the same file after the platform refused [refusedUrl]. Blocks while the
     * Video is looked up, so call it from a download thread only.
     *
     * @param originalUrl the link the player knows, as passed to [register].
     * @return the new link, or null if there is none and the refusal should reach the player.
     * @throws InterruptedIOException when the player cancels the download meanwhile.
     */
    fun replace(originalUrl: String, refusedUrl: String): String? {
        // No lookup if the other download (picture or sound) already brought new links for this one.
        val lookup = synchronized(this) {
            if (currentUrl(originalUrl) == refusedUrl) runningOrNewLookup(originalUrl) else null
        }
        try {
            runBlocking { withTimeoutOrNull(timeoutMs) { lookup?.await() } }
        } catch (e: InterruptedException) {
            // Media3 expects download problems, cancelling included, as IOExceptions.
            throw InterruptedIOException("Cancelled while looking up a new link").apply { initCause(e) }
        }
        val newUrl = currentUrl(originalUrl).takeIf { it != refusedUrl }
        if (newUrl == null) Log.w(TAG, "No new link for ${StreamFile.of(originalUrl)}, the player gets the refusal")
        return newUrl
    }

    /** Joins the lookup already running for this Video or starts one; null if a lookup can't help. */
    private fun runningOrNewLookup(originalUrl: String): Deferred<Unit>? {
        val video = videosByUrl[originalUrl] ?: return null
        // Without knowing the file, no new link could ever be matched to it.
        if (StreamFile.of(originalUrl) == null) return null
        video.lookup?.takeIf { it.isActive }?.let { return it }
        if (video.lookupsLeft == 0) return null
        video.lookupsLeft--
        return lookupScope.async { lookUp(video) }.also { video.lookup = it }
    }

    /** Loads [video] again and stores its new links. On failure the old ones stay, so the refusal stands. */
    private suspend fun lookUp(video: PlayingVideo) {
        try {
            val streams = videoSource.getVideo(video.id).streams
            synchronized(this) {
                streams.forEach { stream -> StreamFile.of(stream.url)?.let { video.newLinks[it] = stream.url } }
            }
            Log.i(TAG, "Link refused, looked up ${video.id} again (${video.lookupsLeft} lookups left)")
        } catch (e: ExtractionError) {
            Log.w(TAG, "Link refused and looking up ${video.id} again failed", e)
        }
    }

    private companion object {
        const val TAG = "StreamLinkSwapper"

        /** About 1 in 4 lookups gives refused links, so three in a row are rarely all bad. */
        const val MAX_LOOKUPS = 3
    }
}
