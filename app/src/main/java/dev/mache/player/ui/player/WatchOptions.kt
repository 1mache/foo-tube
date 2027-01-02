package dev.mache.player.ui.player

/**
 * How the Video plays, and what it can be changed to.
 *
 * @property qualities the heights the Video comes in, highest first, e.g. 1080 for 1080p.
 * @property quality the height playing now; null if unknown.
 */
data class WatchOptions(
    val qualities: List<Int> = emptyList(),
    val quality: Int? = null,
)
