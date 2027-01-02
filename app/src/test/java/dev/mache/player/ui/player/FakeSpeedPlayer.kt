package dev.mache.player.ui.player

import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/**
 * A player that only knows its speed. SimpleBasePlayer is Media3's base for custom players: it tells
 * listeners about every change, which is how the screen learns of a new speed.
 */
@OptIn(UnstableApi::class)
class FakeSpeedPlayer(private var speed: Float = 1f) : SimpleBasePlayer(Looper.getMainLooper()) {

    override fun getState(): State = State.Builder()
        .setAvailableCommands(Player.Commands.Builder().add(Player.COMMAND_SET_SPEED_AND_PITCH).build())
        .setPlaybackParameters(PlaybackParameters(speed))
        .build()

    override fun handleSetPlaybackParameters(playbackParameters: PlaybackParameters): ListenableFuture<*> {
        speed = playbackParameters.speed
        return Futures.immediateVoidFuture()
    }
}
