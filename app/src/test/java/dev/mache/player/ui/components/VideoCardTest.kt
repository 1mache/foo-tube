package dev.mache.player.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Video card (user story 21): thumbnail, duration badge, title, Channel, views and age. */
@RunWith(AndroidJUnit4::class)
class VideoCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val item = VideoItem(
        id = "abc",
        title = "A title",
        channel = Channel(url = "https://example.com/channel/c1", name = "A Channel"),
        duration = 3.minutes + 25.seconds,
        viewCount = 1_000,
        uploadDate = null,
        thumbnailUrl = null,
        isShort = false,
        isLive = false,
    )

    @Test
    fun showsTitleChannelAndDuration() {
        composeRule.setContent { VideoCard(item, onClick = {}) }

        composeRule.onNodeWithText("A title").assertIsDisplayed()
        composeRule.onNodeWithText("A Channel", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("3:25").assertIsDisplayed()
    }

    @Test
    fun liveItemShowsLiveBadgeInsteadOfDuration() {
        composeRule.setContent { VideoCard(item.copy(duration = null, isLive = true), onClick = {}) }

        composeRule.onNodeWithText("LIVE").assertIsDisplayed()
    }

    @Test
    fun clickPassesTheVideoId() {
        var clicked: String? = null
        composeRule.setContent { VideoCard(item, onClick = { clicked = it }) }

        composeRule.onNodeWithText("A title").performClick()

        assertEquals("abc", clicked)
    }
}
