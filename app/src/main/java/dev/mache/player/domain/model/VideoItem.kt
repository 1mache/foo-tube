package dev.mache.player.domain.model

import java.time.Instant
import kotlin.time.Duration

/**
 * A Video as it appears in a list (search results; later the Feed, related Videos, Channel tabs).
 * Lighter than [Video]: lists don't carry Streams or a description. Opening one loads the full
 * [Video] by [id].
 *
 * @property duration Null when unknown, e.g. for Livestreams.
 * @property viewCount Null when the platform hides it.
 * @property uploadDate Null when unknown. In lists the platform only gives "3 days ago", so this is approximate.
 * @property isShort True for Shorts. Lists drop these (see [dev.mache.player.domain.withoutShorts]).
 * @property isLive True for a Livestream that is on air now.
 */
data class VideoItem(
    val id: String,
    val title: String,
    val channel: Channel,
    val duration: Duration?,
    val viewCount: Long?,
    val uploadDate: Instant?,
    val thumbnailUrl: String?,
    val isShort: Boolean,
    val isLive: Boolean,
)
