package dev.mache.player.ui.components

import java.util.Locale
import kotlin.time.Duration

/**
 * Duration badge text: "0:59", "3:25", "1:02:03". Hours appear only when there are any.
 * Locale.ROOT keeps plain ASCII digits whatever the phone's language, like the badge on any player.
 */
fun formatDuration(duration: Duration): String = duration.toComponents { hours, minutes, seconds, _ ->
    if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}
