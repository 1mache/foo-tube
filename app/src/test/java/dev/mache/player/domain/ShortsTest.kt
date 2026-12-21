package dev.mache.player.domain

import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Shorts rule: SPEC "Shorts filter" and user story 35 (never show a Short in a list). */
class ShortsTest {

    @Test
    fun `a Video the extractor flags as short-form is a Short`() {
        assertTrue(isShort(url = "https://example.com/watch?v=abc", flaggedByExtractor = true))
    }

    @Test
    fun `a Video with a shorts URL is a Short even without the extractor flag`() {
        assertTrue(isShort(url = "https://example.com/shorts/abc", flaggedByExtractor = false))
    }

    @Test
    fun `a regular Video is not a Short`() {
        assertFalse(isShort(url = "https://example.com/watch?v=abc", flaggedByExtractor = false))
    }

    @Test
    fun `withoutShorts drops Shorts and keeps the order of the rest`() {
        val first = video("1", isShort = false)
        val short = video("2", isShort = true)
        val last = video("3", isShort = false)

        assertEquals(listOf(first, last), listOf(first, short, last).withoutShorts())
    }

    @Test
    fun `withoutShorts on list items drops Shorts and keeps the order of the rest`() {
        val first = item("1", isShort = false)
        val short = item("2", isShort = true)
        val last = item("3", isShort = false)

        assertEquals(listOf(first, last), listOf(first, short, last).withoutShorts())
    }

    private fun item(id: String, isShort: Boolean) = VideoItem(
        id = id,
        title = "Video $id",
        channel = Channel(url = "https://example.com/channel/c", name = "Channel"),
        duration = null,
        viewCount = null,
        uploadDate = null,
        thumbnailUrl = null,
        isShort = isShort,
        isLive = false,
    )

    private fun video(id: String, isShort: Boolean) = Video(
        id = id,
        title = "Video $id",
        channel = Channel(url = "https://example.com/channel/c", name = "Channel"),
        duration = null,
        viewCount = null,
        uploadDate = null,
        description = "",
        thumbnailUrl = null,
        streams = emptyList(),
        isShort = isShort,
    )
}
