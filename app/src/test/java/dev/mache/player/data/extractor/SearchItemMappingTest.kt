package dev.mache.player.data.extractor

import dev.mache.player.domain.model.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.localization.DateWrapper
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.time.Instant
import kotlin.time.Duration.Companion.seconds

/** Mapping NewPipe's list item (StreamInfoItem, used by search) to our VideoItem. */
class SearchItemMappingTest {

    private val uploaded = Instant.parse("2026-05-01T12:00:00Z")

    @Test
    fun `maps the item details`() {
        val item = streamInfoItem().toVideoItem(id = "abc")

        assertEquals("abc", item.id)
        assertEquals("A title", item.title)
        assertEquals(Channel(url = "https://example.com/channel/c1", name = "A Channel"), item.channel)
        assertEquals(125.seconds, item.duration)
        assertEquals(1_000L, item.viewCount)
        assertEquals(uploaded, item.uploadDate)
        assertFalse(item.isShort)
        assertFalse(item.isLive)
    }

    @Test
    fun `picks the largest thumbnail`() {
        val info = streamInfoItem().apply {
            thumbnails = listOf(
                Image("https://img/small", 90, 120, Image.ResolutionLevel.LOW),
                Image("https://img/large", 720, 1280, Image.ResolutionLevel.HIGH),
            )
        }

        assertEquals("https://img/large", info.toVideoItem("abc").thumbnailUrl)
    }

    @Test
    fun `unknown numbers and dates become null`() {
        val info = streamInfoItem().apply {
            viewCount = -1
            duration = -1
            uploadDate = null
        }

        val item = info.toVideoItem("abc")

        assertNull(item.viewCount)
        assertNull(item.duration)
        assertNull(item.uploadDate)
    }

    @Test
    fun `an item the extractor flags as short-form is a Short`() {
        val info = streamInfoItem().apply { isShortFormContent = true }

        assertTrue(info.toVideoItem("abc").isShort)
    }

    @Test
    fun `an item with a shorts URL is a Short even without the flag`() {
        val info = streamInfoItem(url = "https://example.com/shorts/abc")

        assertTrue(info.toVideoItem("abc").isShort)
    }

    @Test
    fun `a live stream item is live`() {
        val info = streamInfoItem(type = StreamType.LIVE_STREAM)

        assertTrue(info.toVideoItem("abc").isLive)
    }

    private fun streamInfoItem(
        url: String = "https://example.com/watch?v=abc",
        type: StreamType = StreamType.VIDEO_STREAM,
    ) = StreamInfoItem(0, url, "A title", type).apply {
        uploaderName = "A Channel"
        uploaderUrl = "https://example.com/channel/c1"
        duration = 125
        viewCount = 1_000
        uploadDate = DateWrapper(uploaded)
    }
}
