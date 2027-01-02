package dev.mache.player.ui.player

import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.state.rememberPlaybackSpeedState
import dev.mache.player.R

private val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

/**
 * Shows the playback speed and lets the viewer pick another one (user story 8). Hidden while there
 * is no [player], or one that can't change its speed.
 *
 * The player itself holds the speed, so it stays for the next Video until the service stops. Media3's
 * state object reads it, redraws this when it changes, and sets it.
 */
@OptIn(UnstableApi::class) // Media3's Compose state objects are marked "may change".
@Composable
fun SpeedMenu(player: Player?) {
    val state = rememberPlaybackSpeedState(player)
    if (!state.isEnabled) return

    OptionMenu(
        options = SPEEDS,
        selected = state.playbackSpeed,
        label = ::speedLabel,
        description = stringResource(R.string.speed_description, speedLabel(state.playbackSpeed)),
        onSelect = state::updatePlaybackSpeed,
    )
}

/** 1.5 -> "1.5×", and 1.0 -> "1×" without the useless zero. */
private fun speedLabel(speed: Float): String = "${speed.toString().removeSuffix(".0")}×"
