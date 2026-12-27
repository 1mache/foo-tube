package dev.mache.player.playback

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException

/**
 * Keeps playback going when the platform refuses a Stream link with HTTP 403: asks [swapper] for a
 * new link to the same file and requests the same bytes there. The player never sees the refusal.
 *
 * Adapted from Flow, Copyright (C) 2025-2026 A-EDev, GPL-3.0; changed for this app in 2026-12:
 * https://github.com/Flow-Tube/Flow/blob/59398518a648a69a582bc29d236fc75fda755a65/app/src/main/java/io/github/aedev/flow/player/datasource/RefusedStreamRetryDataSource.kt
 */
@OptIn(UnstableApi::class) // DataSource is a "may change" Media3 API.
internal class RefusedStreamDataSource(
    private val upstream: DataSource,
    private val swapper: StreamLinkSwapper,
) : DataSource by upstream {

    /**
     * Opens [dataSpec] at the newest link for its file. A refused link is replaced once per call; if
     * the new one is refused too, the player's own retry calls this again.
     */
    override fun open(dataSpec: DataSpec): Long {
        val originalUrl = dataSpec.uri.toString()
        val url = swapper.currentUrl(originalUrl)
        return try {
            upstream.open(dataSpec.withUri(url.toUri()))
        } catch (e: InvalidResponseCodeException) {
            if (e.responseCode != HTTP_FORBIDDEN) throw e
            // A failed open still has to be closed before the next one.
            upstream.close()
            val newUrl = swapper.replace(originalUrl, refusedUrl = url) ?: throw e
            upstream.open(dataSpec.withUri(newUrl.toUri()))
        }
    }

    // Kotlin's "by" skips methods with a default body in a Java interface. ChunkedDataSource reads
    // the file size from these headers.
    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    private companion object {
        const val HTTP_FORBIDDEN = 403
    }
}
