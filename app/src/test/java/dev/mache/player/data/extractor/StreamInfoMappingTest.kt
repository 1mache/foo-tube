package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Stream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.localization.DateWrapper
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Description
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/** Mapping NewPipe's StreamInfo to our Video: the only place NewPipe types turn into domain types. */
class StreamInfoMappingTest {

    private val uploaded = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    fun `maps the Video details`() {
        val video = streamInfo().toVideo()

        assertEquals("abc", video.id)
        assertEquals("A title", video.title)
        assertEquals(Channel(url = "https://example.com/channel/c1", name = "A Channel"), video.channel)
        assertEquals(125.seconds, video.duration)
        assertEquals(1_000L, video.viewCount)
        assertEquals(uploaded, video.uploadDate)
        assertEquals("A description", video.description)
        assertFalse(video.isShort)
    }

    @Test
    fun `picks the largest thumbnail`() {
        val info = streamInfo().apply {
            thumbnails = listOf(
                Image("https://img/small", 90, 120, Image.ResolutionLevel.LOW),
                Image("https://img/large", 720, 1280, Image.ResolutionLevel.HIGH),
                Image("https://img/medium", 360, 480, Image.ResolutionLevel.MEDIUM),
            )
        }

        assertEquals("https://img/large", info.toVideo().thumbnailUrl)
    }

    @Test
    fun `picks the Channel's largest avatar`() {
        val info = streamInfo().apply {
            uploaderAvatars = listOf(
                Image("https://img/avatar-small", 48, 48, Image.ResolutionLevel.LOW),
                Image("https://img/avatar-large", 176, 176, Image.ResolutionLevel.MEDIUM),
            )
        }

        assertEquals("https://img/avatar-large", info.toVideo().channel.avatarUrl)
    }

    /** The screen reads every description as HTML, which ignores line breaks and treats < as a tag. */
    @Test
    fun `turns a plain text description into HTML`() {
        val info = streamInfo().apply {
            description = Description.of("Q & A: is 1 < 2?\nYes", Description.Type.PLAIN_TEXT)
        }

        assertEquals("Q &amp; A: is 1 &lt; 2?<br>Yes", info.toVideo().description)
    }

    @Test
    fun `keeps an HTML description as it is`() {
        val html = "First<br><a href=\"https://example.com\">a link</a>"
        val info = streamInfo().apply { description = Description.of(html, Description.Type.HTML) }

        assertEquals(html, info.toVideo().description)
    }

    @Test
    fun `maps muxed, video-only and audio Streams`() {
        val info = streamInfo().apply {
            videoStreams = listOf(videoStream("https://s/muxed", "360p", videoOnly = false))
            videoOnlyStreams = listOf(videoStream("https://s/video", "1080p60", videoOnly = true))
            audioStreams = listOf(audioStream("https://s/audio", bitrate = 128))
        }

        // Order carries no meaning (Stream selection sorts), so compare as sets.
        assertEquals(
            setOf(
                Stream("https://s/muxed", Stream.Kind.MUXED, 360, 0, "video/mp4"),
                Stream("https://s/video", Stream.Kind.VIDEO_ONLY, 1080, 0, "video/mp4"),
                Stream("https://s/audio", Stream.Kind.AUDIO_ONLY, null, 128, "audio/mp4"),
            ),
            info.toVideo().streams.toSet(),
        )
    }

    @Test
    fun `marks only original and unlabelled audio tracks as original`() {
        val info = streamInfo().apply {
            audioStreams = listOf(
                audioStream("unlabelled", bitrate = 128, trackType = null),
                audioStream("original", bitrate = 128, trackType = AudioTrackType.ORIGINAL),
                audioStream("dubbed", bitrate = 128, trackType = AudioTrackType.DUBBED),
                audioStream("descriptive", bitrate = 128, trackType = AudioTrackType.DESCRIPTIVE),
                audioStream("secondary", bitrate = 128, trackType = AudioTrackType.SECONDARY),
            )
        }

        val originals = info.toVideo().streams.filter { it.isOriginalAudio }.map { it.url }

        assertEquals(setOf("unlabelled", "original"), originals.toSet())
    }

    @Test
    fun `skips Streams that are not plain downloadable files`() {
        val info = streamInfo().apply {
            videoOnlyStreams = listOf(
                videoStream("https://s/plain", "720p", videoOnly = true),
                videoStream("https://s/manifest.mpd", "1080p", videoOnly = true, delivery = DeliveryMethod.DASH),
            )
        }

        assertEquals(listOf("https://s/plain"), info.toVideo().streams.map { it.url })
    }

    @Test
    fun `unknown view count and zero duration become null`() {
        val info = streamInfo().apply {
            viewCount = -1
            duration = 0
        }

        val video = info.toVideo()

        assertNull(video.viewCount)
        assertNull(video.duration)
    }

    @Test
    fun `a Video the extractor flags as short-form is marked as a Short`() {
        val info = streamInfo().apply { isShortFormContent = true }

        assertTrue(info.toVideo().isShort)
    }

    private fun streamInfo() = StreamInfo(
        0,
        "https://example.com/watch?v=abc",
        "https://example.com/watch?v=abc",
        StreamType.VIDEO_STREAM,
        "abc",
        "A title",
        0,
    ).apply {
        uploaderName = "A Channel"
        uploaderUrl = "https://example.com/channel/c1"
        duration = 125
        viewCount = 1_000
        uploadDate = DateWrapper(uploaded)
        description = Description.of("A description", Description.Type.PLAIN_TEXT)
    }

    private fun videoStream(
        url: String,
        resolution: String,
        videoOnly: Boolean,
        delivery: DeliveryMethod = DeliveryMethod.PROGRESSIVE_HTTP,
    ): VideoStream = VideoStream.Builder()
        .setId(url)
        .setContent(url, true)
        .setMediaFormat(MediaFormat.MPEG_4)
        .setDeliveryMethod(delivery)
        .setResolution(resolution)
        .setIsVideoOnly(videoOnly)
        .build()

    private fun audioStream(
        url: String,
        bitrate: Int,
        trackType: AudioTrackType? = null,
    ): AudioStream = AudioStream.Builder()
        .setId(url)
        .setContent(url, true)
        .setMediaFormat(MediaFormat.M4A)
        .setAverageBitrate(bitrate)
        .setAudioTrackType(trackType)
        .build()
}
