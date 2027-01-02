package dev.mache.player.ui.player

import dev.mache.player.domain.model.Video

/** What the watch screen shows. Sealed, so the screen's `when` must handle every case. */
sealed interface WatchUiState {
    /** The Video is being looked up. */
    data object Loading : WatchUiState

    /** The Video can't play; [error] says why. [videoId] is what retry plays again. */
    data class Error(val videoId: String, val error: Exception) : WatchUiState

    /** The Video's details, shown under the player. */
    data class Details(val video: Video) : WatchUiState
}
