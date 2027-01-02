package dev.mache.player.ui.player

/**
 * How the Video plays, and what it can be changed to.
 *
 * @property qualities the heights the Video comes in, highest first, e.g. 1080 for 1080p.
 * @property quality the height playing now; null if unknown, or without a picture.
 * @property audioOnly true while only the sound plays.
 * @property canPlayAudioOnly false for the rare Video whose sound only comes together with a picture.
 */
data class WatchOptions(
    val qualities: List<Int> = emptyList(),
    val quality: Int? = null,
    val audioOnly: Boolean = false,
    val canPlayAudioOnly: Boolean = true,
)
