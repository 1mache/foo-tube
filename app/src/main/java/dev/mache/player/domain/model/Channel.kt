package dev.mache.player.domain.model

/** A platform account that publishes Videos. [url] is its stable identity on the platform. */
data class Channel(
    val url: String,
    val name: String,
)
