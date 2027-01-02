package dev.mache.player.playback

import dev.mache.player.data.extractor.ExtractionError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

/**
 * Step 5: a Video opened a moment ago opens again without a lookup. Keeps the last 5 Videos for up
 * to an hour, because Stream links stop working after a few hours.
 */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent: virtual-time control
class PlaybackCacheTest {

    private val source = FakeVideoSource(*"abcdef".map { testVideo(it.toString()) }.toTypedArray())
    private var now = Instant.parse("2027-01-02T12:00:00Z")
    private val resolver = PlaybackResolver(source, now = { now })

    @Test
    fun `opening a Video again needs no lookup`() = runTest {
        val first = resolver.resolve("a")
        resolver.resolve("b")

        val again = resolver.resolve("a")

        assertEquals(first, again)
        assertEquals(listOf("a", "b"), source.lookups)
    }

    /** No spinner in between: the details are there before any time passes. */
    @Test
    fun `a Video opened again is ready at once`() = runTest {
        resolver.resolve("a")
        resolver.resolve("b")

        launch { resolver.resolve("a") }
        runCurrent()

        assertEquals("a", (resolver.state.value as PlaybackState.Ready).playback.video.id)
    }

    @Test
    fun `is kept for an hour, then looked up again`() = runTest {
        resolver.resolve("a")

        now += Duration.ofMinutes(59)
        resolver.resolve("a")
        assertEquals(listOf("a"), source.lookups)

        // Counts from the lookup, not from the last time it was opened: the links don't get younger.
        now += Duration.ofMinutes(2)
        resolver.resolve("a")
        assertEquals(listOf("a", "a"), source.lookups)
    }

    @Test
    fun `a sixth Video pushes out the one opened longest ago`() = runTest {
        listOf("a", "b", "c", "d", "e").forEach { resolver.resolve(it) }
        resolver.resolve("a") // Opened again, so now "b" is the one opened longest ago.
        resolver.resolve("f")
        source.lookups.clear()

        listOf("a", "c", "d", "e", "f").forEach { resolver.resolve(it) }
        assertEquals(emptyList<String>(), source.lookups)

        resolver.resolve("b")
        assertEquals(listOf("b"), source.lookups)
    }

    @Test
    fun `a failure is not kept, so retry looks the Video up again`() = runTest {
        source.error = ExtractionError.Network()
        runCatching { resolver.resolve("a") }

        source.error = null
        resolver.resolve("a")

        assertEquals(listOf("a", "a"), source.lookups)
        assertTrue(resolver.state.value is PlaybackState.Ready)
    }

    /** The platform sometimes leaves Streams out of an answer; retry must ask for a new one. */
    @Test
    fun `a Video without playable Streams is not kept`() = runTest {
        val source = FakeVideoSource(testVideo("a", streams = emptyList()))
        val resolver = PlaybackResolver(source)

        repeat(2) { runCatching { resolver.resolve("a") } }

        assertEquals(listOf("a", "a"), source.lookups)
    }

    /** Playback broke down, so the kept links may be dead. */
    @Test
    fun `a forgotten Video is looked up again`() = runTest {
        resolver.resolve("a")
        resolver.resolve("b")

        resolver.forget("a")
        resolver.resolve("a")
        resolver.resolve("b")

        assertEquals(listOf("a", "b", "a"), source.lookups)
    }

    /** The service stops soon after playback does; reopening a Video then should still be instant. */
    @Test
    fun `survives the service stopping`() = runTest {
        resolver.resolve("a")
        resolver.clear()

        resolver.resolve("a")

        assertEquals(listOf("a"), source.lookups)
    }
}
