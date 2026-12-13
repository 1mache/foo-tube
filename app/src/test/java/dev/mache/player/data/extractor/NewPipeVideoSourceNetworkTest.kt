package dev.mache.player.data.extractor

import dev.mache.player.NetworkTest
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.selectStreams
import kotlinx.coroutines.runBlocking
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
}
