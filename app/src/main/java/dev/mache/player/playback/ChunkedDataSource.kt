package dev.mache.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec

/**
 * Reads one file from [upstream] as back-to-back requests of at most [chunkSize] bytes, while the
 * player still sees a single continuous file. The platform slows down open-ended downloads to about
 * 2x playback speed, but serves small bounded ones at full speed (docs/bugs/step2-playback-stall.md).
 */
@OptIn(UnstableApi::class) // DataSource is a "may change" Media3 API.
internal class ChunkedDataSource(
    private val upstream: DataSource,
    private val chunkSize: Long = DEFAULT_CHUNK_SIZE,
) : DataSource by upstream {

    override fun open(dataSpec: DataSpec): Long = TODO("Implemented after the tests are reviewed")

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = TODO("Implemented after the tests are reviewed")

    companion object {
        /** 1 MB: about 8 s of 720p video or 60 s of audio per request. */
        const val DEFAULT_CHUNK_SIZE = 1_000_000L
    }
}
