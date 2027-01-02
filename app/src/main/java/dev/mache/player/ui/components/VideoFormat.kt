package dev.mache.player.ui.components

import android.icu.text.CompactDecimalFormat
import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.mache.player.R
import java.time.Instant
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

/**
 * "A Channel · 1.2K views · 3 days ago", skipping whatever is null or blank. Uses the platform's own
 * formatters (ICU short numbers, relative time) so wording follows the phone's language.
 *
 * @param channelName leave out where the Channel is shown separately.
 */
@Composable
fun metaLine(viewCount: Long?, uploadDate: Instant?, channelName: String? = null): String = listOfNotNull(
    channelName?.takeIf { it.isNotBlank() },
    viewCount?.let { stringResource(R.string.video_views, shortNumber(it)) },
    uploadDate?.let { DateUtils.getRelativeTimeSpanString(it.toEpochMilli()).toString() },
).joinToString(" · ")

/** 1234 -> "1.2K", in the phone's language. */
private fun shortNumber(n: Long): String =
    CompactDecimalFormat.getInstance(Locale.getDefault(), CompactDecimalFormat.CompactStyle.SHORT).format(n)
