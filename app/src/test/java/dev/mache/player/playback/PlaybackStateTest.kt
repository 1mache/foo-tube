package dev.mache.player.playback

import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.NoPlayableStreamException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Step 5: the resolver tells the watch screen what the service is loading or playing. */
@OptIn(ExperimentalCoroutinesApi::class) // runCurrent / advanceUntilIdle: virtual-time controls
class PlaybackStateTest {

    @Test
    fun `starts idle`() {
        assertEquals(PlaybackState.Idle, PlaybackResolver(FakeVideoSource()).state.value)
    }

    @Test
    fun `is loading during the lookup, then ready with what plays`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a")))

        open(resolver, "a")
        runCurrent()
        assertEquals(PlaybackState.Loading("a"), resolver.state.value)

        advanceUntilIdle()
        val ready = resolver.state.value as PlaybackState.Ready
        assertEquals("a", ready.playback.video.id)
        assertEquals("a-video", ready.playback.streams.video?.url)
    }

    @Test
    fun `a failed lookup says which Video and why`() = runTest {
        val error = ExtractionError.AgeRestricted()
        val resolver = PlaybackResolver(FakeVideoSource().also { it.error = error })

        open(resolver, "a")
        advanceUntilIdle()

        assertEquals(PlaybackState.Failed("a", error), resolver.state.value)
    }

    @Test
    fun `a Video without playable Streams fails too`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = emptyList())))

        open(resolver, "a")
        advanceUntilIdle()

        val failed = resolver.state.value as PlaybackState.Failed
        assertTrue(failed.error is NoPlayableStreamException)
    }

    /** Tap a slow Video, then another: the slow answer must not replace the newer one. */
    @Test
    fun `an overtaken lookup doesn't replace the newer Video`() = runTest {
        val source = FakeVideoSource(testVideo("slow"), testVideo("new"), latencyById = mapOf("slow" to 5_000))
        val resolver = PlaybackResolver(source)

        open(resolver, "slow")
        runCurrent()
        open(resolver, "new")
        advanceUntilIdle()

        assertEquals("new", (resolver.state.value as PlaybackState.Ready).playback.video.id)
    }

    @Test
    fun `an overtaken lookup that fails doesn't replace the newer Video`() = runTest {
        // "missing" is not in the source, so its lookup fails, after "new" is ready.
        val source = FakeVideoSource(testVideo("new"), latencyById = mapOf("missing" to 5_000))
        val resolver = PlaybackResolver(source)

        open(resolver, "missing")
        runCurrent()
        open(resolver, "new")
        advanceUntilIdle()

        assertEquals("new", (resolver.state.value as PlaybackState.Ready).playback.video.id)
    }

    /** Or the service would hand the old Video to the player, under the new one's details. */
    @Test
    fun `an overtaken lookup is cancelled instead of returning its Video`() = runTest {
        val source = FakeVideoSource(testVideo("slow"), testVideo("new"), latencyById = mapOf("slow" to 5_000))
        val resolver = PlaybackResolver(source)
        val overtaken = async { runCatching { resolver.resolve("slow") } }
        runCurrent()

        resolver.resolve("new")

        assertTrue(overtaken.await().exceptionOrNull() is CancellationException)
    }

    @Test
    fun `clear goes back to idle, also when a lookup is still running`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a")))
        open(resolver, "a")
        runCurrent()

        resolver.clear()
        assertEquals(PlaybackState.Idle, resolver.state.value)

        advanceUntilIdle()
        assertEquals(PlaybackState.Idle, resolver.state.value)
    }

    /**
     * After a failure nothing plays, so leaving the app stops the service. The message and its retry
     * must still be there when the user comes back, e.g. from turning Wi-Fi on.
     */
    @Test
    fun `clear keeps a failure`() = runTest {
        val error = ExtractionError.Network()
        val resolver = PlaybackResolver(FakeVideoSource().also { it.error = error })
        open(resolver, "a")
        advanceUntilIdle()

        resolver.clear()

        assertEquals(PlaybackState.Failed("a", error), resolver.state.value)
    }

    /** Resolves like the service does: in its own coroutine, which deals with the failure itself. */
    private fun TestScope.open(resolver: PlaybackResolver, id: String) = launch { runCatching { resolver.resolve(id) } }
}
