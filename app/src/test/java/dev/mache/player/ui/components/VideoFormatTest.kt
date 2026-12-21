package dev.mache.player.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Duration badge on Video cards (user story 21): m:ss under an hour, h:mm:ss above. */
class VideoFormatTest {

    @Test
    fun `under a minute`() = assertEquals("0:59", formatDuration(59.seconds))

    @Test
    fun `minutes pad seconds to two digits`() = assertEquals("3:05", formatDuration(3.minutes + 5.seconds))

    @Test
    fun `hours pad minutes and seconds`() =
        assertEquals("1:02:03", formatDuration(1.hours + 2.minutes + 3.seconds))

    @Test
    fun `long videos keep counting hours`() = assertEquals("12:00:00", formatDuration(12.hours))
}
