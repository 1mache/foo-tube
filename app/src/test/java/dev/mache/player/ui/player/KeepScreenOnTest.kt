package dev.mache.player.ui.player

import android.os.Looper
import android.view.View
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dev.mache.player.playback.testVideo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Nobody touches the phone while watching, so the display must not turn itself off meanwhile. */
@RunWith(AndroidJUnit4::class)
class KeepScreenOnTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var view: View
    private var isWatching by mutableStateOf(true)

    @Test
    fun displayStaysOnWhileAVideoPlays() {
        showWatchScreen(FakePlayingPlayer())

        assertTrue(staysOn())
    }

    @Test
    fun displayMayTurnOffWhilePaused() {
        val player = FakePlayingPlayer()
        showWatchScreen(player)
        assertTrue(staysOn())

        composeRule.runOnUiThread { player.pause() }

        assertFalse(staysOn())
    }

    /** Only the sound plays, so there is nothing to look at. */
    @Test
    fun displayMayTurnOffInAudioOnly() {
        showWatchScreen(FakePlayingPlayer(), WatchOptions(audioOnly = true))

        assertFalse(staysOn())
    }

    /** Playback carries on after back, but the rest of the app has no picture to watch. */
    @Test
    fun displayMayTurnOffAfterLeavingTheWatchScreen() {
        showWatchScreen(FakePlayingPlayer())
        assertTrue(staysOn())

        isWatching = false

        assertFalse(staysOn())
    }

    private fun showWatchScreen(player: Player, options: WatchOptions = WatchOptions()) {
        composeRule.setContent {
            view = LocalView.current
            if (isWatching) {
                WatchScreen(WatchUiState.Details(testVideo("1")), player, onPlay = {}, options = options)
            }
        }
    }

    private fun staysOn(): Boolean {
        composeRule.waitForIdle()
        return view.keepScreenOn
    }
}

/** A player in the middle of a Video, that can only play and pause. */
@OptIn(UnstableApi::class)
private class FakePlayingPlayer : SimpleBasePlayer(Looper.getMainLooper()) {

    private var playing = true

    override fun getState(): State = State.Builder()
        .setAvailableCommands(Player.Commands.Builder().add(Player.COMMAND_PLAY_PAUSE).build())
        .setPlaylist(listOf(MediaItemData.Builder("1").build()))
        .setPlaybackState(Player.STATE_READY)
        .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        .build()

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        playing = playWhenReady
        return Futures.immediateVoidFuture()
    }
}
