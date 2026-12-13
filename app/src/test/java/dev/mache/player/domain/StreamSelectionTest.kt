package dev.mache.player.domain

import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Stream.Kind.AUDIO_ONLY
import dev.mache.player.domain.model.Stream.Kind.MUXED
import dev.mache.player.domain.model.Stream.Kind.VIDEO_ONLY
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Stream selection rules: SPEC "Domain logic → Stream selection" plus step 1 decisions. */
class StreamSelectionTest {

    private fun videoOnly(height: Int, bitrate: Int = 0) =
        Stream("v$height-$bitrate", VIDEO_ONLY, height, bitrate, "video/mp4")

    private fun muxed(height: Int) = Stream("m$height", MUXED, height, 0, "video/mp4")

    private fun audio(bitrate: Int) = Stream("a$bitrate", AUDIO_ONLY, null, bitrate, "audio/mp4")

    @Test
    fun `picks the preferred resolution when it exists`() {
        val streams = listOf(videoOnly(1080), videoOnly(720), videoOnly(480), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720))

        assertEquals(videoOnly(720), selected.video)
    }

    @Test
    fun `falls back to the next lower resolution when the preferred one is missing`() {
        val streams = listOf(videoOnly(1080), videoOnly(480), videoOnly(360), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720))

        assertEquals(videoOnly(480), selected.video)
    }

    @Test
    fun `picks the lowest resolution when nothing is at or below the preference`() {
        val streams = listOf(videoOnly(1080), videoOnly(720), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 360))

        assertEquals(videoOnly(720), selected.video)
    }

    @Test
    fun `pairs a video-only Stream with the highest-bitrate audio Stream`() {
        val streams = listOf(videoOnly(720), audio(48), audio(160), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720))

        assertEquals(audio(160), selected.audio)
    }

    @Test
    fun `prefers higher bitrate between Streams of the same resolution`() {
        val streams = listOf(videoOnly(720, bitrate = 1000), videoOnly(720, bitrate = 2500), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720))

        assertEquals(videoOnly(720, bitrate = 2500), selected.video)
    }

    @Test
    fun `prefers video-only plus audio over muxed at the same resolution`() {
        val streams = listOf(muxed(360), videoOnly(360), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 360))

        assertEquals(SelectedStreams(video = videoOnly(360), audio = audio(128)), selected)
    }

    @Test
    fun `uses a muxed Stream alone when no video-only Stream fits the preference`() {
        val streams = listOf(videoOnly(720), muxed(360), audio(128))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 480))

        assertEquals(SelectedStreams(video = muxed(360), audio = null), selected)
    }

    @Test
    fun `uses muxed when video-only Streams exist but no audio Stream does`() {
        val streams = listOf(videoOnly(720), muxed(360))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720))

        assertEquals(SelectedStreams(video = muxed(360), audio = null), selected)
    }

    @Test
    fun `audio-only returns the best audio Stream and no video Stream`() {
        val streams = listOf(videoOnly(720), muxed(360), audio(64), audio(160))

        val selected = selectStreams(streams, StreamPreference(maxHeight = 720, audioOnly = true))

        assertNull(selected.video)
        assertEquals(audio(160), selected.audio)
    }

    @Test(expected = NoPlayableStreamException::class)
    fun `an empty Stream list is a clear error`() {
        selectStreams(emptyList(), StreamPreference(maxHeight = 720))
    }

    @Test(expected = NoPlayableStreamException::class)
    fun `audio-only without any audio Stream is a clear error`() {
        selectStreams(listOf(videoOnly(720)), StreamPreference(maxHeight = 720, audioOnly = true))
    }
}
