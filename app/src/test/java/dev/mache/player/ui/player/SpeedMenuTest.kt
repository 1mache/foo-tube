package dev.mache.player.ui.player

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.playback.testVideo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** User story 8: changing the playback speed. The player holds the speed, so nothing else stores it. */
@RunWith(AndroidJUnit4::class)
class SpeedMenuTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pickingASpeedChangesThePlayersSpeed() {
        val player = FakeSpeedPlayer()
        composeRule.setContent { SpeedMenu(player) }

        composeRule.onNodeWithText("1×").performClick()
        composeRule.onNodeWithText("1.5×").performClick()
        composeRule.waitForIdle()

        assertEquals(1.5f, player.playbackParameters.speed)
        composeRule.onNodeWithText("1.5×").assertIsDisplayed() // The button follows; the menu is closed.
        composeRule.onNodeWithText("1×").assertDoesNotExist()
    }

    @Test
    fun offersHalfToDoubleSpeed() {
        composeRule.setContent { SpeedMenu(FakeSpeedPlayer(speed = 1.25f)) }

        composeRule.onNodeWithText("1.25×").performClick()

        listOf("0.5×", "0.75×", "1×", "1.5×", "1.75×", "2×").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
    }

    /** The speed may have been set before the screen opened, e.g. for the Video before. */
    @Test
    fun showsTheSpeedThePlayerAlreadyHas() {
        composeRule.setContent { SpeedMenu(FakeSpeedPlayer(speed = 2f)) }

        composeRule.onNodeWithText("2×").assertIsDisplayed()
    }

    @Test
    fun isHiddenUntilThePlayerIsConnected() {
        composeRule.setContent { SpeedMenu(player = null) }

        composeRule.onNodeWithText("1×").assertDoesNotExist()
    }

    @Test
    fun isOnTheWatchScreen() {
        composeRule.setContent {
            WatchScreen(WatchUiState.Details(testVideo("1")), player = FakeSpeedPlayer(), onPlay = {})
        }

        composeRule.onNodeWithText("1×").assertIsDisplayed()
    }
}
