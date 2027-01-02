package dev.mache.player.ui.player

import app.cash.turbine.test
import dev.mache.player.MainDispatcherRule
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.playback.FakeVideoSource
import dev.mache.player.playback.PlaybackResolver
import dev.mache.player.playback.testVideo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** SPEC step 5: the watch screen follows the Video the playback service was asked to play. */
class WatchViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun `shows loading, then the Video's details`() = runTest {
        val video = testVideo("a")
        val resolver = PlaybackResolver(FakeVideoSource(video))

        WatchViewModel(resolver).state.test {
            assertEquals(WatchUiState.Loading, awaitItem())
            resolver.resolve("a")
            assertEquals(WatchUiState.Details(video), awaitItem())
        }
    }

    /** The app was opened from the notification: the Video was loaded before the screen existed. */
    @Test
    fun `shows a Video that was already playing`() = runTest {
        val video = testVideo("a")
        val resolver = PlaybackResolver(FakeVideoSource(video))
        resolver.resolve("a")

        WatchViewModel(resolver).state.test {
            assertEquals(WatchUiState.Details(video), expectMostRecentItem())
        }
    }

    @Test
    fun `shows why a Video failed, and its details once a retry works`() = runTest {
        val video = testVideo("a")
        val error = ExtractionError.Network()
        val source = FakeVideoSource(video).also { it.error = error }
        val resolver = PlaybackResolver(source)

        WatchViewModel(resolver).state.test {
            assertEquals(WatchUiState.Loading, awaitItem())
            runCatching { resolver.resolve("a") }
            assertEquals(WatchUiState.Error("a", error), awaitItem())

            source.error = null
            resolver.resolve("a")
            assertEquals(WatchUiState.Loading, awaitItem())
            assertEquals(WatchUiState.Details(video), awaitItem())
        }
    }
}
