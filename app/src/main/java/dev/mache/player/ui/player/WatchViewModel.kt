package dev.mache.player.ui.player

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mache.player.playback.PlaybackResolver
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/** Turns what the playback service is doing into what the watch screen shows. */
@HiltViewModel
class WatchViewModel @Inject constructor(resolver: PlaybackResolver) : ViewModel() {
    val state: StateFlow<WatchUiState> by lazy { TODO("step 5, feature 1") }
}
