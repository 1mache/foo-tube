package dev.mache.player.ui.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.NoPlayableStreamException
import dev.mache.player.playback.testVideo
import dev.mache.player.ui.search.videoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** User stories 12 and 14: details under the player, and a clear message when a Video can't play. */
@RunWith(AndroidJUnit4::class)
class WatchScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val played = mutableListOf<String>()

    @Test
    fun showsTheVideosDetails() {
        show(WatchUiState.Details(testVideo("1", description = "About this Video")))

        composeRule.onNodeWithText("Video 1").assertIsDisplayed()
        composeRule.onNodeWithText("1.2K views").assertIsDisplayed()
        composeRule.onNodeWithText("A Channel").assertIsDisplayed()
        composeRule.onNodeWithText("About this Video").assertIsDisplayed()
    }

    @Test
    fun readsTheDescriptionAsHtml() {
        show(WatchUiState.Details(testVideo("1", description = "Q &amp; A with <b>guests</b>")))

        composeRule.onNodeWithText("Q & A with guests").assertIsDisplayed()
    }

    @Test
    fun longDescriptionExpandsAndCollapses() {
        show(WatchUiState.Details(testVideo("1", description = (1..10).joinToString("<br>") { "Line $it" })))
        val description = composeRule.onNodeWithText("Line 1", substring = true)
        val collapsed = description.getUnclippedBoundsInRoot().height

        composeRule.onNodeWithText("Show more").performClick()
        assertTrue(description.getUnclippedBoundsInRoot().height > collapsed * 2)

        // The longer text pushed the button below the small test screen.
        composeRule.onNodeWithText("Show less").performScrollTo().performClick()
        assertEquals(collapsed, description.getUnclippedBoundsInRoot().height)
    }

    @Test
    fun shortDescriptionHasNothingToExpand() {
        show(WatchUiState.Details(testVideo("1", description = "Short")))

        composeRule.onNodeWithText("Short").assertIsDisplayed()
        composeRule.onNodeWithText("Show more").assertDoesNotExist()
    }

    /** User story 15: keep watching from the list under the description. */
    @Test
    fun tappingARelatedVideoPlaysIt() {
        show(WatchUiState.Details(testVideo("1", related = listOf(videoItem("2"), videoItem("3")))))

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Video 3"))
        composeRule.onNodeWithText("Video 3").performClick()

        assertEquals(listOf("3"), played)
    }

    /** User story 7. The button shows what plays now; the menu offers the rest. */
    @Test
    fun qualityMenuOffersTheVideosQualities() {
        val picked = mutableListOf<Int>()
        composeRule.setContent {
            WatchScreen(
                state = WatchUiState.Details(testVideo("1")),
                player = null,
                onPlay = {},
                options = WatchOptions(qualities = listOf(1080, 720, 360), quality = 720),
                onSelectQuality = { picked += it },
            )
        }
        composeRule.onNodeWithText("360p").assertDoesNotExist()

        composeRule.onNodeWithText("720p").performClick()
        composeRule.onNodeWithText("1080p").assertIsDisplayed()
        composeRule.onNodeWithText("360p").performClick()

        assertEquals(listOf(360), picked)
        composeRule.onNodeWithText("1080p").assertDoesNotExist() // Picking closes the menu.
    }

    /** User story 9. */
    @Test
    fun audioOnlySwitchesOnAndOff() {
        val switchedTo = mutableListOf<Boolean>()
        var options by mutableStateOf(WatchOptions(qualities = listOf(720), quality = 720))
        composeRule.setContent {
            WatchScreen(
                state = WatchUiState.Details(testVideo("1")),
                player = null,
                onPlay = {},
                options = options,
                onSetAudioOnly = { switchedTo += it },
            )
        }

        composeRule.onNodeWithText("Audio only").assertIsNotSelected().performClick()
        assertEquals(listOf(true), switchedTo)

        // The screen shows what the service does, so the switch turns once the service has changed.
        options = WatchOptions(qualities = listOf(720), quality = null, audioOnly = true)
        composeRule.onNodeWithText("Audio only").assertIsSelected().performClick()
        assertEquals(listOf(true, false), switchedTo)
        composeRule.onNodeWithText("720p").assertDoesNotExist() // No picture, so no quality to pick.
    }

    @Test
    fun audioOnlyIsHiddenWhenTheVideoCannotPlayThatWay() {
        showWithPlayer(WatchOptions(canPlayAudioOnly = false))

        composeRule.onNodeWithText("Audio only").assertDoesNotExist()
    }

    @Test
    fun audioOnlyShowsTheThumbnailInsteadOfThePicture() {
        showWithPlayer(WatchOptions(audioOnly = true))

        composeRule.onNodeWithTag(ARTWORK_TAG, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun aVideoWithAPictureIsNotCoveredByItsThumbnail() {
        showWithPlayer(WatchOptions(quality = 720))

        composeRule.onNodeWithTag(ARTWORK_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    private fun showWithPlayer(options: WatchOptions) = composeRule.setContent {
        WatchScreen(WatchUiState.Details(testVideo("1")), player = FakeSpeedPlayer(), onPlay = {}, options = options)
    }

    @Test
    fun errorSaysWhyAndRetryPlaysTheVideoAgain() {
        show(WatchUiState.Error("abc", ExtractionError.AgeRestricted()))

        composeRule.onNodeWithText("This Video is age-restricted").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf("abc"), played)
    }

    @Test
    fun aVideoWithoutPlayableStreamsHasItsOwnMessage() {
        show(WatchUiState.Error("abc", NoPlayableStreamException("No playable Stream available")))

        composeRule.onNodeWithText("This Video has nothing the app can play").assertIsDisplayed()
    }

    /** Full screen by rotating: only the player is left. */
    @Test
    @Config(qualifiers = "land")
    fun landscapeShowsOnlyThePlayer() {
        show(WatchUiState.Details(testVideo("1")))

        composeRule.onNodeWithText("Loading player…").assertIsDisplayed()
        composeRule.onNodeWithText("Video 1").assertDoesNotExist()
    }

    /** No player: these tests are about what's around it. It shows its "Loading player…" text. */
    private fun show(state: WatchUiState) = composeRule.setContent {
        WatchScreen(state = state, player = null, onPlay = { played += it })
    }
}
