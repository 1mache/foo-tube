package dev.mache.player.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.IOException

/**
 * Step 2 stall fix A (docs/bugs/step2-playback-stall.md): one long read becomes back-to-back
 * bounded requests, and the player can't tell the difference.
 * Runs on Robolectric because [DataSpec] needs Android's [Uri].
 */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class ChunkedDataSourceTest {

    /**
     * Stands in for the HTTP layer: serves [file] and records every request as "first-last".
     * [sendsTotalSize] false leaves out the Content-Range header; [failAt] refuses requests that
     * start at that byte, like the platform's 403.
     */
    private class FakeServer(
        private val file: ByteArray,
        private val sendsTotalSize: Boolean = true,
        private val failAt: Long? = null,
    ) : DataSource {
        val requests = mutableListOf<String>()
        val refused = IOException("403")
        var isOpen = false
            private set
        private var position = 0
        private var end = 0
        private var headers = emptyMap<String, List<String>>()

        override fun open(dataSpec: DataSpec): Long {
            check(!isOpen) { "Previous request was not closed" }
            isOpen = true
            val isOpenEnded = dataSpec.length == C.LENGTH_UNSET.toLong()
            requests += "${dataSpec.position}-" + if (isOpenEnded) "" else "${dataSpec.position + dataSpec.length - 1}"
            if (dataSpec.position == failAt) throw refused
            position = dataSpec.position.toInt()
            end = if (isOpenEnded) file.size else minOf(file.size.toLong(), dataSpec.position + dataSpec.length).toInt()
            headers = if (sendsTotalSize) {
                mapOf("Content-Range" to listOf("bytes $position-${end - 1}/${file.size}"))
            } else {
                emptyMap()
            }
            return if (isOpenEnded) (end - position).toLong() else dataSpec.length
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (position == end) return C.RESULT_END_OF_INPUT
            val count = minOf(length, end - position)
            file.copyInto(buffer, offset, position, position + count)
            position += count
            return count
        }

        override fun getResponseHeaders() = headers
        override fun getUri(): Uri? = if (isOpen) URI else null
        override fun close() { isOpen = false }
        override fun addTransferListener(transferListener: TransferListener) = Unit
    }

    private fun file(size: Int) = ByteArray(size) { it.toByte() }

    private fun spec(position: Long = 0, length: Long = C.LENGTH_UNSET.toLong()) = DataSpec(URI, position, length)

    /** Reads in small steps until the end, the way the player does. */
    private fun DataSource.readAll(): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4)
        while (true) {
            val count = read(buffer, 0, buffer.size)
            if (count == C.RESULT_END_OF_INPUT) return out.toByteArray()
            out.write(buffer, 0, count)
        }
    }

    @Test
    fun `splits an open-ended read into bounded requests`() {
        val server = FakeServer(file(25))
        val source = ChunkedDataSource(server, chunkSize = 10)

        source.open(spec())

        assertArrayEquals(file(25), source.readAll())
        assertEquals(listOf("0-9", "10-19", "20-24"), server.requests)
    }

    @Test
    fun `reports the size of the whole file, not of one chunk`() {
        val source = ChunkedDataSource(FakeServer(file(25)), chunkSize = 10)

        assertEquals(25L, source.open(spec()))
    }

    @Test
    fun `starts in the middle after a seek`() {
        val server = FakeServer(file(25))
        val source = ChunkedDataSource(server, chunkSize = 10)

        assertEquals(13L, source.open(spec(position = 12)))

        assertArrayEquals(file(25).copyOfRange(12, 25), source.readAll())
        assertEquals(listOf("12-21", "22-24"), server.requests)
    }

    @Test
    fun `makes no extra request when the file ends exactly on a chunk`() {
        val server = FakeServer(file(20))
        val source = ChunkedDataSource(server, chunkSize = 10)

        source.open(spec())

        assertArrayEquals(file(20), source.readAll())
        assertEquals(listOf("0-9", "10-19"), server.requests)
    }

    @Test
    fun `stops where the player asked, even across chunks`() {
        val server = FakeServer(file(25))
        val source = ChunkedDataSource(server, chunkSize = 10)

        assertEquals(12L, source.open(spec(position = 2, length = 12)))

        assertArrayEquals(file(25).copyOfRange(2, 14), source.readAll())
        assertEquals(listOf("2-11", "12-13"), server.requests)
    }

    @Test
    fun `reads the whole file when the server does not tell its size`() {
        val source = ChunkedDataSource(FakeServer(file(25), sendsTotalSize = false), chunkSize = 10)

        assertEquals(C.LENGTH_UNSET.toLong(), source.open(spec()))

        assertArrayEquals(file(25), source.readAll())
    }

    @Test
    fun `passes on an error from a later chunk`() {
        val server = FakeServer(file(25), failAt = 10)
        val source = ChunkedDataSource(server, chunkSize = 10)
        source.open(spec())

        try {
            source.readAll()
            fail("Expected the server's error")
        } catch (e: IOException) {
            assertSame(server.refused, e)
        }
    }

    @Test
    fun `can be closed midway and opened again`() {
        val server = FakeServer(file(25))
        val source = ChunkedDataSource(server, chunkSize = 10)
        source.open(spec())
        source.read(ByteArray(4), 0, 4)
        source.close()
        assertTrue(!server.isOpen)

        source.open(spec(position = 20))

        assertArrayEquals(file(25).copyOfRange(20, 25), source.readAll())
    }

    @Test
    fun `exposes the server's response headers`() {
        val source = ChunkedDataSource(FakeServer(file(25)), chunkSize = 10)

        source.open(spec())

        assertEquals(listOf("bytes 0-9/25"), source.responseHeaders["Content-Range"])
    }

    private companion object {
        val URI: Uri = Uri.parse("https://example.com/stream")
    }
}
