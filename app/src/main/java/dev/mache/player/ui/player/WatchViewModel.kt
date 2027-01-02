package dev.mache.player.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.availableHeights
import dev.mache.player.domain.canPlayAudioOnly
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
class WatchViewModel @Inject constructor(private val resolver: PlaybackResolver) : ViewModel() {

    /** What to draw. The 5 s grace keeps it alive through a rotation. */
    val state: StateFlow<WatchUiState> = resolver.state
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), resolver.state.value.toUiState())

    /** What can be changed about how the Video plays. Apart from [state], so a change redraws only its button. */
    val options: StateFlow<WatchOptions> = resolver.state
        .map { it.toOptions() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), resolver.state.value.toOptions())

    /**
     * What to ask the service for when audio-only is switched on or off. Keeps the picked quality, so
     * switching off brings it back. Null while no Video plays.
     */
    fun preferenceWithAudioOnly(audioOnly: Boolean): StreamPreference? =
        (resolver.state.value as? PlaybackState.Ready)?.preference?.copy(audioOnly = audioOnly)

    private fun PlaybackState.toOptions(): WatchOptions = when (this) {
        is PlaybackState.Ready -> WatchOptions(
            qualities = availableHeights(playback.video.streams),
            quality = playback.streams.video?.height,
            audioOnly = preference.audioOnly,
            canPlayAudioOnly = canPlayAudioOnly(playback.video.streams),
        )
        else -> WatchOptions()
    }

    private fun PlaybackState.toUiState(): WatchUiState = when (this) {
        PlaybackState.Idle, is PlaybackState.Loading -> WatchUiState.Loading
        is PlaybackState.Ready -> WatchUiState.Details(playback.video)
        is PlaybackState.Failed -> WatchUiState.Error(videoId, error)
    }
}
