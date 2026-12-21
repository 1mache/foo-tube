package dev.mache.player.domain

import dev.mache.player.domain.model.Video
import dev.mache.player.domain.model.VideoItem

/**
 * True when a Video is a Short. Trusts the extractor's flag first; the "/shorts/" URL check
 * covers sources that don't set the flag (RSS feed entries may not, see SPEC step 1 notes).
 * Duration is not used: Shorts can run up to 3 minutes, so a length cutoff would hide real Videos.
 */
fun isShort(url: String, flaggedByExtractor: Boolean): Boolean =
    flaggedByExtractor || "/shorts/" in url

/** Removes Shorts from a list, keeping the order of the rest. Every list source applies this. */
fun List<Video>.withoutShorts(): List<Video> = filterNot { it.isShort }

/** Same as the [Video] version, for list items. JvmName: both erase to `withoutShorts(List)` on the JVM. */
@JvmName("withoutShortItems")
fun List<VideoItem>.withoutShorts(): List<VideoItem> = filterNot { it.isShort }
