package dev.mache.player.ui.components

import android.icu.text.CompactDecimalFormat
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.mache.player.R
import dev.mache.player.domain.model.VideoItem
import java.util.Locale

/**
 * One Video in a list (user story 21): 16:9 thumbnail with a duration or LIVE badge, then title,
 * and a line with Channel, views and age. Tapping anywhere passes the Video's ID to [onClick].
 * Reused by every Video list: search now, the Feed, related Videos and Channels later.
 */
@Composable
fun VideoCard(item: VideoItem, onClick: (videoId: String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth().clickable { onClick(item.id) }) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.DarkGray)) {
            // Coil loads off the main thread and caches; no thumbnail just leaves the gray box.
            AsyncImage(
                model = item.thumbnailUrl,
                contentDescription = null, // The title below already says what this is.
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            badgeText(item)?.let { Badge(it, Modifier.align(Alignment.BottomEnd)) }
        }
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metaLine(item),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** LIVE for Livestreams, else the duration; nothing when the length is unknown. */
@Composable
private fun badgeText(item: VideoItem): String? = when {
    item.isLive -> stringResource(R.string.video_live)
    else -> item.duration?.let(::formatDuration)
}

/** Small dark label over the thumbnail's corner (duration or LIVE). */
@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .padding(6.dp)
            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    )
}

/**
 * "A Channel · 1.2K views · 3 days ago", skipping whatever is unknown. Uses the platform's own
 * formatters (ICU short numbers, relative time) so wording follows the phone's language.
 */
@Composable
private fun metaLine(item: VideoItem): String = listOfNotNull(
    item.channel.name.takeIf { it.isNotBlank() },
    item.viewCount?.let { stringResource(R.string.video_views, shortNumber(it)) },
    item.uploadDate?.let { DateUtils.getRelativeTimeSpanString(it.toEpochMilli()).toString() },
).joinToString(" · ")

/** 1234 -> "1.2K", in the phone's language. */
private fun shortNumber(n: Long): String =
    CompactDecimalFormat.getInstance(Locale.getDefault(), CompactDecimalFormat.CompactStyle.SHORT).format(n)
