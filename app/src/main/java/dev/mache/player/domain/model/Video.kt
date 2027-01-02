package dev.mache.player.domain.model

import java.time.Instant
import kotlin.time.Duration

/**
 * One watchable item on the platform, with everything needed to show and play it.
 *
 * @property duration Null when unknown, e.g. for Livestreams.
 * @property viewCount Null when the platform hides it.
 * @property description HTML: links and line breaks are tags.
 * @property thumbnailUrl The largest thumbnail available, or null if there is none.
 * @property isShort True for Shorts. Lists drop these (see [dev.mache.player.domain.withoutShorts]).
 */
data class Video(
    val id: String,
    val title: String,
    val channel: Channel,
    val duration: Duration?,
    val viewCount: Long?,
    val uploadDate: Instant?,
    val description: String,
    val thumbnailUrl: String?,
    val streams: List<Stream>,
    val isShort: Boolean,
)
