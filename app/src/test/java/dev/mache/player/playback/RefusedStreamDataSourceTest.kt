package dev.mache.player.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import androidx.media3.datasource.TransferListener
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.SelectedStreams
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Stream.Kind.AUDIO_ONLY
import dev.mache.player.domain.model.Stream.Kind.VIDEO_ONLY
import dev.mache.player.domain.model.Video
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.InterruptedIOException
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread

/**
 * Stream links refused with HTTP 403 (docs/bugs/stream-links-403.md): the download moves to a new
 * link for the same file, and the player doesn't notice.
 *
 * Tests go through [RefusedStreamDataSource] with a real [StreamLinkSwapper]; only the platform is
 * fake. Runs on Robolectric because [DataSpec] needs Android's [Uri].
 */
@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class RefusedStreamDataSourceTest {

    /**
     * Stands in for the platform's file server. Every link serves [FILE]; the link itself says how
     * it misbehaves (see [link]). Records each request as "link number: first-last byte".
     */
    private class FakeServer(private val onRefused: () -> Unit = {}) : DataSource {
        val requests = mutableListOf<String>()
        private var isOpen = false
        private var position = 0
        private var end = 0

        override fun open(dataSpec: DataSpec): Long {
            check(!isOpen) { "Previous request was not closed" }
            isOpen = true
            val link = dataSpec.uri
            position = dataSpec.position.toInt()
            end = minOf(FILE.size, position + dataSpec.length.toInt())
            requests += "${link.getQueryParameter("lookup")}: $position-${end - 1}"

            link.getQueryParameter("status")?.let { throw httpError(it.toInt(), dataSpec) }
            // Like the real platform: a request reaching past the cut-off is refused as a whole.
            val servesUpTo = link.getQueryParameter("servesUpTo")?.toInt() ?: FILE.size
            if (end > servesUpTo) {
                onRefused()
                throw httpError(403, dataSpec)
            }
            return dataSpec.length
        }

        private fun httpError(status: Int, dataSpec: DataSpec) =
            InvalidResponseCodeException(status, null, null, emptyMap(), dataSpec, ByteArray(0))

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (position == end) return C.RESULT_END_OF_INPUT
            val count = minOf(length, end - position)
            FILE.copyInto(buffer, offset, position, position + count)
            position += count
            return count
        }

        override fun getResponseHeaders() =
            mapOf("Content-Range" to listOf("bytes $position-${end - 1}/${FILE.size}"))

        override fun getUri(): Uri? = null
        override fun close() { isOpen = false }
        override fun addTransferListener(transferListener: TransferListener) = Unit
    }

    /** Answers lookup number 1, 2, ... with the links [answer] returns, and counts the lookups. */
    private class FakeVideoSource(private val answer: (lookup: Int) -> List<String>) : VideoSource {
        val lookups = AtomicInteger()
        override suspend fun getVideo(id: String): Video {
            assertEquals(VIDEO_ID, id)
            return video(answer(lookups.incrementAndGet()))
        }
    }

    /** A swapper for a Video that is already playing from [playing]: its video link, then its audio link. */
    private fun swapper(source: VideoSource, vararg playing: String, timeoutMs: Long = 10_000) =
        StreamLinkSwapper(source, timeoutMs).apply { register(playback(*playing)) }

    /** The Video playing from [links]: its video link, then its audio link. */
    private fun playback(vararg links: String): ResolvedPlayback {
        val video = video(links.toList())
        return ResolvedPlayback(video, SelectedStreams(video.streams[0], video.streams.getOrNull(1)))
    }

    /** One request for bytes 10-19 of [url]. */
    private fun chunk(url: String) = DataSpec(Uri.parse(url), 10, 10)

    private fun assertFailsWith(status: Int, source: DataSource, request: DataSpec) {
        val error = assertThrows(InvalidResponseCodeException::class.java) { source.open(request) }
        assertEquals(status, error.responseCode)
    }

    private fun Thread.isWaiting() = state == Thread.State.WAITING || state == Thread.State.TIMED_WAITING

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
    fun `a working link plays without another lookup`() {
        val videoSource = FakeVideoSource { listOf(link(it)) }
        val server = FakeServer()
        val source = RefusedStreamDataSource(server, swapper(videoSource, link(0)))

        source.open(chunk(link(0)))

        assertArrayEquals(FILE.copyOfRange(10, 20), source.readAll())
        assertEquals(listOf("0: 10-19"), server.requests)
        assertEquals(0, videoSource.lookups.get())
    }

    @Test
    fun `when a link is cut off midway, the rest of the file comes from a new link`() {
        val cutOff = link(0, servesUpTo = 10)
        val server = FakeServer()
        val refusable = RefusedStreamDataSource(server, swapper(FakeVideoSource { listOf(link(it)) }, cutOff))
        // Wrapped the way PlaybackService does it.
        val source = ChunkedDataSource(refusable, chunkSize = 10)

        source.open(DataSpec(Uri.parse(cutOff)))

        assertArrayEquals(FILE, source.readAll())
        // Same bytes again on link 1, then straight to link 1 without trying link 0 first.
        assertEquals(listOf("0: 0-9", "0: 10-19", "1: 10-19", "1: 20-24"), server.requests)
    }

    @Test
    fun `a new link that is refused too is replaced on the player's next try`() {
        val cutOff = link(0, servesUpTo = 10)
        val videoSource = FakeVideoSource { listOf(link(it, servesUpTo = if (it == 1) 10 else null)) }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, cutOff))

        assertFailsWith(403, source, chunk(cutOff))
        source.close()
        source.open(chunk(cutOff))

        assertArrayEquals(FILE.copyOfRange(10, 20), source.readAll())
        assertEquals(2, videoSource.lookups.get())
    }

    @Test
    fun `stops looking up after three lookups for one Video`() {
        val cutOff = link(0, servesUpTo = 10)
        val videoSource = FakeVideoSource { listOf(link(it, servesUpTo = 10)) }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, cutOff))

        repeat(5) {
            assertFailsWith(403, source, chunk(cutOff))
            source.close()
        }

        assertEquals(3, videoSource.lookups.get())
    }

    @Test
    fun `video and audio refused at the same time share one lookup`() {
        val videoLink = link(0, itag = 136, servesUpTo = 10)
        val audioLink = link(0, itag = 251, servesUpTo = 10)
        val bothRefused = CountDownLatch(2)
        val downloadThreads = CopyOnWriteArrayList<Thread>()
        val videoSource = FakeVideoSource {
            bothRefused.await(5, SECONDS)
            // Answer only once both downloads wait, so the second has to join the running lookup.
            val deadline = System.nanoTime() + SECONDS.toNanos(5)
            while (!downloadThreads.all { it.isWaiting() } && System.nanoTime() < deadline) Thread.sleep(5)
            assertTrue("Downloads don't wait for the lookup", downloadThreads.all { it.isWaiting() })
            listOf(link(it, itag = 136), link(it, itag = 251))
        }
        val swapper = swapper(videoSource, videoLink, audioLink)
        // The player downloads picture and sound on two threads.
        val threads = Executors.newFixedThreadPool(2) { task -> Thread(task).also(downloadThreads::add) }

        val downloads = listOf(videoLink, audioLink).map { url ->
            threads.submit<ByteArray> {
                RefusedStreamDataSource(FakeServer(onRefused = bothRefused::countDown), swapper)
                    .apply { open(chunk(url)) }
                    .readAll()
            }
        }

        try {
            downloads.forEach { assertArrayEquals(FILE.copyOfRange(10, 20), it.get(10, SECONDS)) }
        } finally {
            threads.shutdownNow()
        }
        assertEquals(1, videoSource.lookups.get())
    }

    @Test
    fun `never continues in a different file`() {
        val cutOff = link(0, lastModified = 1, servesUpTo = 10)
        // Same quality, but encoded again since: byte 10 is a different moment in that file.
        val videoSource = FakeVideoSource { listOf(link(it, lastModified = 2), link(it, itag = 251)) }
        val server = FakeServer()
        val source = RefusedStreamDataSource(server, swapper(videoSource, cutOff))

        assertFailsWith(403, source, chunk(cutOff))

        assertEquals(listOf("0: 10-19"), server.requests)
    }

    @Test
    fun `a link that does not say which file it is goes to the player without a lookup`() {
        val nameless = "https://example.com/play?lookup=0&servesUpTo=10"
        val videoSource = FakeVideoSource { listOf(link(it)) }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, nameless))

        assertFailsWith(403, source, chunk(nameless))

        assertEquals(0, videoSource.lookups.get())
    }

    @Test
    fun `other server errors go to the player without a lookup`() {
        val broken = link(0) + "&status=500"
        val videoSource = FakeVideoSource { listOf(link(it)) }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, broken))

        assertFailsWith(500, source, chunk(broken))

        assertEquals(0, videoSource.lookups.get())
    }

    @Test
    fun `a refused link of an unknown Video goes to the player`() {
        val unknown = link(7, servesUpTo = 10)
        val videoSource = FakeVideoSource { listOf(link(it)) }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, link(0)))

        assertFailsWith(403, source, chunk(unknown))

        assertEquals(0, videoSource.lookups.get())
    }

    @Test
    fun `the player gets the refusal when the lookup fails`() {
        val cutOff = link(0, servesUpTo = 10)
        val source = RefusedStreamDataSource(
            FakeServer(),
            swapper(FakeVideoSource { throw ExtractionError.Network() }, cutOff),
        )

        assertFailsWith(403, source, chunk(cutOff))
    }

    @Test
    fun `the player gets the refusal when the lookup takes too long`() {
        val cutOff = link(0, servesUpTo = 10)
        val release = CountDownLatch(1)
        val lookupFinished = AtomicBoolean()
        // Blocks its thread like NewPipe's network calls do, so cancelling alone can't stop it.
        val videoSource = FakeVideoSource {
            release.await(5, SECONDS)
            lookupFinished.set(true)
            listOf(link(it))
        }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, cutOff, timeoutMs = 50))

        assertFailsWith(403, source, chunk(cutOff))

        assertFalse("Waited for the slow lookup", lookupFinished.get())
        release.countDown()
    }

    @Test
    fun `a seek or stop during the lookup ends the download at once`() {
        val cutOff = link(0, servesUpTo = 10)
        val lookupStarted = CountDownLatch(1)
        val release = CountDownLatch(1)
        val videoSource = FakeVideoSource {
            lookupStarted.countDown()
            release.await(5, SECONDS)
            listOf(link(it))
        }
        val source = RefusedStreamDataSource(FakeServer(), swapper(videoSource, cutOff))
        val error = AtomicReference<Throwable>()
        val download = thread { runCatching { source.open(chunk(cutOff)) }.onFailure(error::set) }
        assertTrue("No lookup started: ${error.get()}", lookupStarted.await(5, SECONDS))

        // How Media3 cancels a download: it interrupts the thread.
        download.interrupt()
        download.join(2_000)

        assertFalse("Still waiting for the lookup", download.isAlive)
        assertTrue("Got ${error.get()}", error.get() is InterruptedIOException)
        release.countDown()
    }

    /** Another quality is another video file, but the sound usually stays the same file. */
    @Test
    fun `changing the quality keeps the new links already found`() {
        val cutOffAudio = link(0, itag = AUDIO_ITAG, servesUpTo = 10)
        val cutOff360p = link(0, itag = 134, servesUpTo = 10)
        val videoSource = FakeVideoSource { lookup ->
            listOf(link(lookup), link(lookup, itag = 134), link(lookup, itag = AUDIO_ITAG))
        }
        val swapper = swapper(videoSource, link(0), cutOffAudio)
        RefusedStreamDataSource(FakeServer(), swapper).open(chunk(cutOffAudio)) // Finds new links.
        val server = FakeServer()
        val source = RefusedStreamDataSource(server, swapper)

        swapper.register(playback(cutOff360p, cutOffAudio))
        source.open(chunk(cutOffAudio))
        source.close()
        source.open(chunk(cutOff360p))

        // Straight to the links from lookup 1, for both files.
        assertEquals(listOf("1: 10-19", "1: 10-19"), server.requests)
        assertEquals(1, videoSource.lookups.get())
    }

    /** A Video opened again comes from the cache with the links it had, and deserves a fresh start. */
    @Test
    fun `playing the same links again allows three more lookups`() {
        val cutOff = link(0, servesUpTo = 10)
        val videoSource = FakeVideoSource { listOf(link(it, servesUpTo = 10)) }
        val swapper = swapper(videoSource, cutOff)
        val source = RefusedStreamDataSource(FakeServer(), swapper)
        repeat(4) {
            assertFailsWith(403, source, chunk(cutOff))
            source.close()
        }
        assertEquals(3, videoSource.lookups.get())

        swapper.register(playback(cutOff))
        assertFailsWith(403, source, chunk(cutOff))

        assertEquals(4, videoSource.lookups.get())
    }

    private companion object {
        const val AUDIO_ITAG = 251
        const val VIDEO_ID = "abc"
        val FILE = ByteArray(25) { it.toByte() }

        /**
         * A Stream link from lookup number [lookup]; 0 is the one playback started with. As on the
         * platform, itag (format), lmt (when it was encoded) and clen (size) tell which file it is.
         *
         * @param servesUpTo bytes served before the link answers 403; null serves the whole file.
         */
        fun link(lookup: Int, itag: Int = 136, lastModified: Int = 1, servesUpTo: Int? = null) =
            "https://example.com/play?lookup=$lookup&itag=$itag&lmt=$lastModified&clen=${FILE.size}" +
                servesUpTo?.let { "&servesUpTo=$it" }.orEmpty()

        /** A Video with one Stream per link; itag 251 is audio, anything else video. */
        fun video(links: List<String>) = Video(
            id = VIDEO_ID,
            title = "A Video",
            channel = Channel(url = "https://example.com/channel/1", name = "A Channel"),
            duration = null,
            viewCount = null,
            uploadDate = null,
            description = "",
            thumbnailUrl = null,
            streams = links.map { url ->
                if ("itag=251" in url) Stream(url, AUDIO_ONLY, null, 160, "audio/webm")
                else Stream(url, VIDEO_ONLY, 720, 2500, "video/mp4")
            },
            isShort = false,
        )
    }
}
