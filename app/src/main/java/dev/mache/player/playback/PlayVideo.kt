package dev.mache.player.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/**
 * Plays the Video with platform ID [videoId]. If it is already loaded it carries on where it is, and
 * resumes if it was paused. A finished or broken down Video starts over.
 *
 * The MediaItem carries only the ID; the service turns it into Stream URLs
 * (PlaybackService.ResolvingCallback).
 */
fun Player.playVideo(videoId: String) {
    if (!hasLoaded(videoId)) {
        // Stop the old Video now. The new one replaces it only once it's looked up, so until then, or
        // for good if the lookup fails, the old one would play on behind the new one's screen.
        clearMediaItems()
        setMediaItem(MediaItem.Builder().setMediaId(videoId).build())
        prepare()
    }
    play()
}

/** True while the Video is loading, playing or paused. The player goes idle after an error. */
private fun Player.hasLoaded(videoId: String): Boolean =
    currentMediaItem?.mediaId == videoId &&
        (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_READY)
