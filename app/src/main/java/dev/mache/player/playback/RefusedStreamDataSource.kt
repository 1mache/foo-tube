package dev.mache.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec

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

    override fun open(dataSpec: DataSpec): Long = TODO()
}
