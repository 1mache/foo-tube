package dev.mache.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpUtil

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

    /** What the player asked for; every chunk is a slice of it. */
    private lateinit var request: DataSpec

    /** Bytes the player should get in total, or [UNKNOWN] if the server doesn't tell the file's size. */
    private var totalBytes = UNKNOWN
    private var bytesRead = 0L
    private var bytesReadInChunk = 0L

    /**
     * Opens the first chunk at [dataSpec]'s position.
     *
     * @return the size of everything the player asked for, not of one chunk; the player uses it to
     *   work out where the file ends.
     */
    override fun open(dataSpec: DataSpec): Long {
        request = dataSpec
        totalBytes = dataSpec.length
        bytesRead = 0
        openNextChunk()
        if (totalBytes == UNKNOWN) {
            // The reply to a bounded request still names the full size: "bytes 0-999999/75024681".
            val contentRange = responseHeaders["Content-Range"]?.firstOrNull()
            val fileSize = HttpUtil.getDocumentSize(contentRange)
            if (fileSize != UNKNOWN) totalBytes = fileSize - dataSpec.position
        }
        return totalBytes
    }

    /** Reads from the current chunk, and moves on to the next one when it runs out. */
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        while (true) {
            val count = upstream.read(buffer, offset, length)
            if (count != C.RESULT_END_OF_INPUT) {
                bytesRead += count
                bytesReadInChunk += count
                return count
            }
            // An empty chunk also means the end. It is the only sign when the size is unknown.
            if (bytesRead == totalBytes || bytesReadInChunk == 0L) return C.RESULT_END_OF_INPUT
            upstream.close()
            openNextChunk()
        }
    }

    // Kotlin's "by" skips methods that have a default body in a Java interface, so without this
    // the player would always get an empty map.
    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    private fun openNextChunk() {
        val length = if (totalBytes == UNKNOWN) chunkSize else minOf(chunkSize, totalBytes - bytesRead)
        bytesReadInChunk = 0
        upstream.open(request.subrange(bytesRead, length))
    }

    companion object {
        /** 1 MB: about 8 s of 720p video or 60 s of audio per request. */
        const val DEFAULT_CHUNK_SIZE = 1_000_000L

        /** Media3's marker for "length not known", as a Long to match the byte counts here. */
        private const val UNKNOWN = C.LENGTH_UNSET.toLong()
    }
}
