package dev.mache.player.playback

import dev.mache.player.domain.StreamPreference

/** What the playback service is doing with the last Video it was asked to play. */
sealed interface PlaybackState {
    /** Nothing was asked for yet, or the service stopped. */
    data object Idle : PlaybackState

    /** Looking the Video up. */
    data class Loading(val videoId: String) : PlaybackState

    /**
     * Looked up and handed to the player.
     * @property preference what the Streams were picked for.
     */
    data class Ready(val playback: ResolvedPlayback, val preference: StreamPreference) : PlaybackState

    /**
     * The Video can't play.
     * @property error an ExtractionError, or a NoPlayableStreamException when no Stream fits.
     */
    data class Failed(val videoId: String, val error: Exception) : PlaybackState
}
