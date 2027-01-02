package dev.mache.player.playback

import android.os.Bundle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import dev.mache.player.domain.StreamPreference

// A MediaController is a remote control for the player in the service. It has no button for "play
// other Streams of this Video", so this file adds one. The service handles it in onCustomCommand.
// https://developer.android.com/media/media3/session/control-playback#custom-commands

/** Asks the service to play the current Video with another [StreamPreference]. */
internal val SET_PREFERENCE = SessionCommand("dev.mache.player.SET_PREFERENCE", Bundle.EMPTY)

private const val KEY_MAX_HEIGHT = "max_height"
private const val KEY_AUDIO_ONLY = "audio_only"

/** Plays the current Video with [preference], from the same position. */
fun MediaController.changePreference(preference: StreamPreference) {
    sendCustomCommand(SET_PREFERENCE, preference.toBundle())
}

/** Packs the preference for the trip to the service: commands only carry Bundles. */
fun StreamPreference.toBundle(): Bundle = Bundle().apply {
    putInt(KEY_MAX_HEIGHT, maxHeight)
    putBoolean(KEY_AUDIO_ONLY, audioOnly)
}

/** The preference packed by [toBundle]. */
fun Bundle.toStreamPreference(): StreamPreference = StreamPreference(
    maxHeight = getInt(KEY_MAX_HEIGHT),
    audioOnly = getBoolean(KEY_AUDIO_ONLY),
)
