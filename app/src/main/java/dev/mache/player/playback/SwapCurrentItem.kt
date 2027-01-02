package dev.mache.player.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * Replaces what is playing with [mediaItem], the same Video from other Streams, at the same position.
 * The rest of the queue stays, and a paused Video stays paused.
 */
internal fun Player.swapCurrentItem(mediaItem: MediaItem) {
    // Both read first: replacing starts the new item from the beginning.
    val index = currentMediaItemIndex
    val position = currentPosition
    replaceMediaItem(index, mediaItem)
    seekTo(index, position)
    // Only matters after an error, when the player is idle: another quality may be the way out.
    prepare()
}
