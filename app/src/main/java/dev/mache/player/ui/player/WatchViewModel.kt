package dev.mache.player.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mache.player.playback.PlaybackResolver
import dev.mache.player.playback.PlaybackState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Turns what the playback service is doing into what the watch screen shows. It never loads a Video
 * itself: [PlaybackResolver] is one shared object, so the screen follows whatever the service plays,
 * also when the notification opened it.
 */
@HiltViewModel
class WatchViewModel @Inject constructor(resolver: PlaybackResolver) : ViewModel() {

    /** What to draw. The 5 s grace keeps it alive through a rotation. */
    val state: StateFlow<WatchUiState> = resolver.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), resolver.state.value.toUiState())

    /** What can be changed about how the Video plays. */
    val options: StateFlow<WatchOptions> by lazy { TODO("step 5, feature 4") }

    private fun PlaybackState.toUiState(): WatchUiState = when (this) {
        PlaybackState.Idle, is PlaybackState.Loading -> WatchUiState.Loading
        is PlaybackState.Ready -> WatchUiState.Details(playback.video)
        is PlaybackState.Failed -> WatchUiState.Error(videoId, error)
    }
}
