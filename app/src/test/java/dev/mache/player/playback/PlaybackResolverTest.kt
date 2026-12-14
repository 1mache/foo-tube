package dev.mache.player.playback

import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.NoPlayableStreamException
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Stream.Kind.AUDIO_ONLY
import dev.mache.player.domain.model.Stream.Kind.VIDEO_ONLY
import dev.mache.player.domain.model.Video
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

/** SPEC step 2: the service turns a Video ID into a Video plus the Streams to play. */
class PlaybackResolverTest {

    /** Returns [video] for its own ID, or throws [error] when set. */
    private class FakeVideoSource(
        private val video: Video? = null,
        private val error: Exception? = null,
    ) : VideoSource {
        override suspend fun getVideo(id: String): Video {
            error?.let { throw it }
            return video?.takeIf { it.id == id } ?: throw ExtractionError.Unavailable()
        }
    }

    private fun video(streams: List<Stream>) = Video(
        id = "abc",
        title = "A Video",
        channel = Channel(url = "https://example.com/channel/1", name = "A Channel"),
        duration = null,
        viewCount = null,
        uploadDate = null,
        description = "",
        thumbnailUrl = "https://example.com/thumb.jpg",
        streams = streams,
        isShort = false,
    )

    private val video1080 = Stream("v1080", VIDEO_ONLY, 1080, 4000, "video/mp4")
    private val video720 = Stream("v720", VIDEO_ONLY, 720, 2500, "video/mp4")
    private val audioLow = Stream("a48", AUDIO_ONLY, null, 48, "audio/mp4")
    private val audioHigh = Stream("a160", AUDIO_ONLY, null, 160, "audio/mp4")

    @Test
    fun `returns the Video with 720p paired with the best audio by default`() = runTest {
        val video = video(listOf(video1080, video720, audioLow, audioHigh))

        val resolved = PlaybackResolver(FakeVideoSource(video)).resolve("abc")

        assertEquals(video, resolved.video)
        assertEquals(video720, resolved.streams.video)
        assertEquals(audioHigh, resolved.streams.audio)
    }

    @Test
    fun `passes extraction errors through unchanged`() = runTest {
        val error = ExtractionError.AgeRestricted()

        try {
            PlaybackResolver(FakeVideoSource(error = error)).resolve("abc")
            fail("Expected the source's error")
        } catch (e: ExtractionError) {
            assertSame(error, e)
        }
    }

    @Test(expected = NoPlayableStreamException::class)
    fun `fails when the Video has no playable Stream`() = runTest {
        // Video-only without any audio is silent, so nothing can play.
        PlaybackResolver(FakeVideoSource(video(listOf(video720)))).resolve("abc")
    }
}
