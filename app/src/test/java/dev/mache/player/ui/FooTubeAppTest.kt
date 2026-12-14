package dev.mache.player.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Compose UI test, run on the JVM through Robolectric (no device needed).
 * Checks the app's root screen renders. Screen tests from step 3 on follow this shape.
 *
 * Step 2: the root is the player screen. Robolectric runs no playback service, so the screen
 * stays in its "connecting" state, which is what this checks.
 */
@RunWith(AndroidJUnit4::class)
class FooTubeAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rootScreenShowsPlayerWhileConnecting() {
        composeRule.setContent { FooTubeApp() }

        composeRule.onNodeWithText("Loading player…").assertIsDisplayed()
    }
}
