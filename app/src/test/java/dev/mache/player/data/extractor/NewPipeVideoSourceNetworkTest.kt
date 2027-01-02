package dev.mache.player.data.extractor

import dev.mache.player.NetworkTest
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.selectStreams
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category

/**
 * Talks to the real platform: run with `-PnetworkTests`. Failing here while unit tests pass
 * usually means the platform changed and the pinned NewPipe Extractor needs a bump.
 */
@Category(NetworkTest::class)
class NewPipeVideoSourceNetworkTest {

    private val source = NewPipeVideoSource(OkHttpDownloader(OkHttpClient()))

    @Test
    fun `fetches a known public Video with playable Streams`() = runBlocking {
        // The platform's first upload: public since 2005, never edited. NewPipe's own tests rely on it.
        val video = source.getVideo("jNQXAC9IVRw")

        assertEquals("Me at the zoo", video.title)
        assertEquals("jawed", video.channel.name)
        assertEquals(19L, video.duration?.inWholeSeconds)
        assertTrue(video.streams.isNotEmpty())

        val selected = selectStreams(video.streams, StreamPreference(maxHeight = 720))
        assertNotNull(selected.video)
    }

    @Test
    fun `a known Video comes with related Videos`() = runBlocking {
        val related = source.getVideo("jNQXAC9IVRw").related

        assertTrue("No related Videos", related.isNotEmpty())
        assertTrue("Without a title: $related", related.all { it.title.isNotBlank() })
        assertTrue("Shorts in $related", related.none { it.isShort })
    }

    /**
     * Swapping a refused link (StreamLinkSwapper) continues at the same byte of a new link, which is
     * only safe if both lead to the same file. Checks that the platform's links still tell us so.
     */
    @Test
    fun `two lookups of a Video give links to the same files`() = runBlocking {
        val first = source.getVideo("jNQXAC9IVRw")
        val second = source.getVideo("jNQXAC9IVRw")

        val playing = selectStreams(first.streams, StreamPreference(maxHeight = 720))
        val newFiles = second.streams.map { fileOf(it.url) }
        listOfNotNull(playing.video, playing.audio).forEach { stream ->
            val file = fileOf(stream.url)
            assertTrue("Link does not name its file: $file", file.none { it == null })
            assertTrue("$file is not among $newFiles", file in newFiles)
        }
    }

    /** What identifies a file in its link: format, encoding time and size. */
    private fun fileOf(url: String): List<String?> =
        listOf("itag", "lmt", "clen").map { url.toHttpUrl().queryParameter(it) }
}
