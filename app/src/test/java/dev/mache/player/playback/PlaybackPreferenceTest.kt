package dev.mache.player.playback

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.StreamPreference
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** User story 7: changing the quality of the Video that is playing. Robolectric, because of Bundle. */
@RunWith(AndroidJUnit4::class)
class PlaybackPreferenceTest {

    private val source = FakeVideoSource(
        testVideo("a", streams = streamsIn(1080, 720, 360)),
        testVideo("b", streams = streamsIn(1080, 720, 360)),
    )
    private val resolver = PlaybackResolver(source)
    private val in360p = StreamPreference(maxHeight = 360)

    @Test
    fun `picks other Streams of the same Video without a lookup`() = runTest {
        resolver.resolve("a")

        val changed = resolver.changePreference(in360p)

        assertEquals("a", changed?.video?.id)
        assertEquals(360, changed?.streams?.video?.height)
        assertEquals(PlaybackState.Ready(changed!!, in360p), resolver.state.value)
        assertEquals(listOf("a"), source.lookups)
    }

    /** Swapping would only interrupt playback. */
    @Test
    fun `picking the quality that already plays changes nothing`() = runTest {
        resolver.resolve("a")

        assertNull(resolver.changePreference(StreamPreference(maxHeight = 720)))
    }

    @Test
    fun `does nothing when no Video is playing`() = runTest {
        assertNull(resolver.changePreference(in360p))
        assertEquals(PlaybackState.Idle, resolver.state.value)

        val error = ExtractionError.Network()
        source.error = error
        runCatching { resolver.resolve("a") }
        assertNull(resolver.changePreference(in360p))
        assertEquals(PlaybackState.Failed("a", error), resolver.state.value)
    }

    @Test
    fun `the next Video is back at 720p`() = runTest {
        resolver.resolve("a")
        resolver.changePreference(in360p)

        assertEquals(720, resolver.resolve("b").streams.video?.height)
        // Also one that comes from the cache.
        assertEquals(720, resolver.resolve("a").streams.video?.height)
    }

    /** E.g. tapped again after bad internet broke it down, or to replay it once it finished. */
    @Test
    fun `playing the same Video again keeps the picked quality`() = runTest {
        resolver.resolve("a")
        resolver.changePreference(in360p)

        assertEquals(360, resolver.resolve("a").streams.video?.height)
        assertEquals(in360p, (resolver.state.value as PlaybackState.Ready).preference)
    }

    // --- Audio-only (user story 9) ---

    @Test
    fun `audio-only leaves out the picture, and the same sound carries on`() = runTest {
        val before = resolver.resolve("a")

        val changed = resolver.changePreference(StreamPreference(maxHeight = 720, audioOnly = true))

        assertNull(changed?.streams?.video)
        assertEquals(before.streams.audio, changed?.streams?.audio)
        assertEquals(listOf("a"), source.lookups)
    }

    @Test
    fun `the next Video after an audio-only one has a picture`() = runTest {
        resolver.resolve("a")
        resolver.changePreference(StreamPreference(maxHeight = 720, audioOnly = true))

        assertEquals(720, resolver.resolve("b").streams.video?.height)
    }

    /** Sound and picture in one file: nothing to play alone. What plays must not be disturbed. */
    @Test
    fun `audio-only without a separate sound changes nothing`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = listOf(muxed))))
        resolver.resolve("a")
        val before = resolver.state.value

        assertNull(resolver.changePreference(StreamPreference(maxHeight = 720, audioOnly = true)))

        assertEquals(before, resolver.state.value)
    }

    /**
     * The platform's answers vary, so playing a broken down Video again can bring it without a
     * separate sound. The error screen has no audio-only switch, so insisting would be a dead end.
     */
    @Test
    fun `a Video that lost its separate sound plays with its picture again`() = runTest {
        var streams = streamsIn(720)
        val source = object : VideoSource {
            override suspend fun getVideo(id: String) = testVideo(id, streams = streams)
        }
        val resolver = PlaybackResolver(source)
        resolver.resolve("a")
        resolver.changePreference(StreamPreference(maxHeight = 720, audioOnly = true))
        resolver.forget("a")
        streams = listOf(muxed)

        assertEquals(muxed, resolver.resolve("a").streams.video)
        assertEquals(false, (resolver.state.value as PlaybackState.Ready).preference.audioOnly)
    }

    /** The choice travels to the service as a Bundle, Android's format for data between processes. */
    @Test
    fun `a preference survives the trip to the service`() {
        listOf(in360p, StreamPreference(maxHeight = 1080, audioOnly = true)).forEach {
            assertEquals(it, it.toBundle().toStreamPreference())
        }
    }
}
