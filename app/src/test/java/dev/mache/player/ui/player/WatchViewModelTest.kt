package dev.mache.player.ui.player

import app.cash.turbine.test
import dev.mache.player.MainDispatcherRule
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.StreamPreference
import dev.mache.player.playback.FakeVideoSource
import dev.mache.player.playback.PlaybackResolver
import dev.mache.player.playback.muxed
import dev.mache.player.playback.streamsIn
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

    @Test
    fun `offers the Video's qualities and marks the one playing`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = streamsIn(1080, 720, 360))))

        WatchViewModel(resolver).options.test {
            assertEquals(WatchOptions(), awaitItem())
            resolver.resolve("a")
            assertEquals(WatchOptions(qualities = listOf(1080, 720, 360), quality = 720), awaitItem())

            resolver.changePreference(StreamPreference(maxHeight = 360))
            assertEquals(WatchOptions(qualities = listOf(1080, 720, 360), quality = 360), awaitItem())
        }
    }

    /** What plays, not what was asked for: this Video has no 720p. */
    @Test
    fun `marks the quality that plays when the preferred one is missing`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = streamsIn(1080, 480))))
        resolver.resolve("a")

        WatchViewModel(resolver).options.test {
            assertEquals(480, expectMostRecentItem().quality)
        }
    }

    // --- Audio-only ---

    @Test
    fun `says when only the sound plays`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a")))
        resolver.resolve("a")
        resolver.changePreference(StreamPreference(maxHeight = 720, audioOnly = true))

        WatchViewModel(resolver).options.test {
            val options = expectMostRecentItem()
            assertEquals(true, options.audioOnly)
            assertEquals(null, options.quality)
        }
    }

    @Test
    fun `says when a Video can't play without its picture`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = listOf(muxed))))
        resolver.resolve("a")

        WatchViewModel(resolver).options.test {
            assertEquals(false, expectMostRecentItem().canPlayAudioOnly)
        }
    }

    @Test
    fun `switching audio-only on and off keeps the picked quality`() = runTest {
        val resolver = PlaybackResolver(FakeVideoSource(testVideo("a", streams = streamsIn(1080, 720, 360))))
        val viewModel = WatchViewModel(resolver)
        resolver.resolve("a")
        resolver.changePreference(StreamPreference(maxHeight = 360))

        val on = viewModel.preferenceWithAudioOnly(true)
        assertEquals(StreamPreference(maxHeight = 360, audioOnly = true), on)
        resolver.changePreference(on!!)

        assertEquals(StreamPreference(maxHeight = 360, audioOnly = false), viewModel.preferenceWithAudioOnly(false))
    }

    @Test
    fun `there is nothing to switch while no Video plays`() {
        assertEquals(null, WatchViewModel(PlaybackResolver(FakeVideoSource())).preferenceWithAudioOnly(true))
    }
}
