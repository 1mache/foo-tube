package dev.mache.player.domain.model

/**
 * A platform account that publishes Videos. [url] is its stable identity on the platform.
 *
 * @property avatarUrl The Channel's picture. Null when there is none, and in lists, which don't carry it.
 */
data class Channel(
    val url: String,
    val name: String,
    val avatarUrl: String? = null,
)
