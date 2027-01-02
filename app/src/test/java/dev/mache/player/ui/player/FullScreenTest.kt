package dev.mache.player.ui.player

import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.playback.testVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Full screen means the phone is in landscape. The button asks Android to turn the screen, which also
 * works with rotation lock on.
 *
 * The test phone never really turns: tests check what was asked for, and start in landscape where
 * they need it. Uses a real (empty) activity, because it owns the orientation and the back button.
 */
@RunWith(AndroidJUnit4::class)
class FullScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var isWatching by mutableStateOf(true)

    @Test
    fun buttonTurnsTheScreenToLandscape() {
        showWatchScreen()

        composeRule.onNodeWithContentDescription("Full screen").performClick()

        assertEquals(SCREEN_ORIENTATION_SENSOR_LANDSCAPE, askedOrientation())
    }

    @Test
    @Config(qualifiers = "land")
    fun buttonInFullScreenTurnsTheScreenBack() {
        showWatchScreen()

        composeRule.onNodeWithContentDescription("Leave full screen").performClick()

        assertEquals(SCREEN_ORIENTATION_PORTRAIT, askedOrientation())
    }

    @Test
    @Config(qualifiers = "land")
    fun backLeavesFullScreenBeforeTheWatchScreen() {
        showWatchScreen()

        pressBack()

        assertTrue("Left the watch screen", isWatching)
        assertEquals(SCREEN_ORIENTATION_PORTRAIT, askedOrientation())
    }

    /** Android may refuse to turn the screen, e.g. on tablets or in split screen. Back must not get stuck. */
    @Test
    @Config(qualifiers = "land")
    fun backStillWorksWhenTheScreenDoesNotTurn() {
        showWatchScreen()

        pressBack()
        pressBack()

        assertFalse("Stuck on the watch screen", isWatching)
    }

    @Test
    fun backOutsideFullScreenLeavesTheWatchScreen() {
        showWatchScreen()

        pressBack()

        assertFalse(isWatching)
    }

    /** The rest of the app turns with the phone again. */
    @Test
    fun leavingTheWatchScreenStopsForcingTheOrientation() {
        showWatchScreen()
        composeRule.onNodeWithContentDescription("Full screen").performClick()
        assertEquals(SCREEN_ORIENTATION_SENSOR_LANDSCAPE, askedOrientation())

        isWatching = false

        assertEquals(SCREEN_ORIENTATION_UNSPECIFIED, askedOrientation())
    }

    /** A Video that fails in full screen has no player, so no button: back is the way out. */
    @Test
    @Config(qualifiers = "land")
    fun backLeavesFullScreenFromAnError() {
        showWatchScreen(WatchUiState.Error("1", ExtractionError.Network()))

        pressBack()

        assertTrue("Left the watch screen", isWatching)
        assertEquals(SCREEN_ORIENTATION_PORTRAIT, askedOrientation())
    }

    /** The button belongs to the player's controls, so it hides with them. */
    @Test
    fun buttonHidesWithTheControls() {
        showWatchScreen()
        composeRule.onNodeWithContentDescription("Full screen").assertIsDisplayed()

        // Not performClick: that taps the middle of the player, where the play button is.
        composeRule.onNodeWithContentDescription("Show or hide controls").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.onNodeWithContentDescription("Full screen").assertDoesNotExist()
    }

    /** Android restarts the activity when e.g. the dark theme switches on. That is not leaving the screen. */
    @Test
    fun anActivityRestartStaysInFullScreen() {
        showWatchScreen()
        composeRule.onNodeWithContentDescription("Full screen").performClick()
        composeRule.waitForIdle()
        val activity = composeRule.activity

        composeRule.activityRule.scenario.recreate()

        assertEquals(SCREEN_ORIENTATION_SENSOR_LANDSCAPE, activity.requestedOrientation)
    }

    @Test
    @Config(qualifiers = "land")
    fun fullScreenHidesTheSystemBarsUntilTheWatchScreenCloses() {
        showWatchScreen()
        assertFalse("Bars over the Video", areSystemBarsVisible())

        isWatching = false

        assertTrue("Bars still hidden", areSystemBarsVisible())
    }

    private fun areSystemBarsVisible(): Boolean {
        composeRule.waitForIdle()
        val insets = ViewCompat.getRootWindowInsets(composeRule.activity.window.decorView)
        return insets!!.isVisible(WindowInsetsCompat.Type.statusBars())
    }

    /** As in FooTubeApp: back on the watch screen closes it. */
    private fun showWatchScreen(state: WatchUiState = WatchUiState.Details(testVideo("1"))) {
        composeRule.setContent {
            if (isWatching) {
                BackHandler { isWatching = false }
                WatchScreen(state, player = FakeSpeedPlayer(), onPlay = {})
            }
        }
    }

    private fun askedOrientation(): Int {
        composeRule.waitForIdle()
        return composeRule.activity.requestedOrientation
    }

    private fun pressBack() {
        composeRule.waitForIdle()
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }
}
