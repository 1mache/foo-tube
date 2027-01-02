package dev.mache.player.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import dev.mache.player.R
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.model.VideoItem
import dev.mache.player.ui.components.Centered
import dev.mache.player.ui.components.Message
import dev.mache.player.ui.components.VideoCard
import dev.mache.player.ui.components.errorText
import dev.mache.player.ui.components.metaLine

/** How much of a long description shows before "Show more". */
private const val COLLAPSED_LINES = 3

/**
 * The player with the Video's details and related Videos under it (user stories 14 and 15). In full screen only the
 * player is left (see [rememberFullScreen]). A Video that can't play shows why instead, with a retry (user story 12).
 *
 * @param player the connected controller, or null while still connecting.
 * @param onPlay called with a Video's ID to play it: a related Video was tapped, or retry.
 * @param options how the Video plays, and what it can be changed to.
 * @param onSelectQuality called with the picked height, e.g. 1080 for 1080p.
 * @param onSetAudioOnly called with true to play only the sound, false to bring the picture back.
 */
@Composable
fun WatchScreen(
    state: WatchUiState,
    player: Player?,
    onPlay: (videoId: String) -> Unit,
    modifier: Modifier = Modifier,
    options: WatchOptions = WatchOptions(),
    onSelectQuality: (height: Int) -> Unit = {},
    onSetAudioOnly: (Boolean) -> Unit = {},
) {
    // Before the error check, so back leaves full screen from an error too.
    val fullScreen = rememberFullScreen()
    if (state is WatchUiState.Error) {
        Box(modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Message(errorText(state.error), onRetry = { onPlay(state.videoId) })
        }
        return
    }

    val thumbnailUrl = (state as? WatchUiState.Details)?.video?.thumbnailUrl
    if (fullScreen.isActive) {
        PlayerScreen(player, fullScreen, modifier, options.audioOnly, thumbnailUrl)
    } else {
        Column(modifier.fillMaxSize().safeDrawingPadding()) {
            PlayerScreen(
                player = player,
                fullScreen = fullScreen,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                audioOnly = options.audioOnly,
                thumbnailUrl = thumbnailUrl,
            )
            when (state) {
                // A new Video starts scrolled to the top, with its description collapsed.
                is WatchUiState.Details -> key(state.video.id) {
                    Details(state.video, player, options, onPlay, onSelectQuality, onSetAudioOnly)
                }
                else -> Centered(Modifier.padding(24.dp)) { CircularProgressIndicator() }
            }
        }
    }
}

/** Everything under the player, scrolling together. */
@Composable
private fun Details(
    video: Video,
    player: Player?,
    options: WatchOptions,
    onPlay: (videoId: String) -> Unit,
    onSelectQuality: (height: Int) -> Unit,
    onSetAudioOnly: (Boolean) -> Unit,
) {
    // Not on the whole list: thumbnails go from edge to edge, as in search.
    val sides = Modifier.padding(horizontal = 12.dp)
    LazyColumn(
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(sides) {
                Text(video.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = metaLine(video.viewCount, video.uploadDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                options.quality?.let { QualityMenu(options.qualities, it, onSelectQuality) }
                SpeedMenu(player)
                if (options.canPlayAudioOnly) {
                    FilterChip(
                        selected = options.audioOnly,
                        onClick = { onSetAudioOnly(!options.audioOnly) },
                        label = { Text(stringResource(R.string.audio_only)) },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        item { ChannelRow(video.channel, sides) }
        if (video.description.isNotBlank()) item { Description(video.description, sides) }
        items(video.related, key = VideoItem::id) { item -> VideoCard(item, onClick = onPlay) }
    }
}

/** Shows the quality playing now, and lets the viewer pick another one (user story 7). */
@Composable
private fun QualityMenu(qualities: List<Int>, quality: Int, onSelect: (height: Int) -> Unit) {
    OptionMenu(
        options = qualities,
        selected = quality,
        label = { "${it}p" },
        description = stringResource(R.string.quality_description, quality),
        onSelect = onSelect,
    )
}

/** The Channel's picture and name. Opening the Channel from here comes with its screen (step 8). */
@Composable
private fun ChannelRow(channel: Channel, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = channel.avatarUrl,
            contentDescription = null, // The name next to it already says whose picture this is.
            // Without a picture, or until it loads, a gray circle shows.
            modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.DarkGray),
        )
        Text(channel.name, style = MaterialTheme.typography.titleSmall)
    }
}

/** The description, cut to [COLLAPSED_LINES] with a button to see the rest when it is longer. */
@Composable
private fun Description(html: String, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    // remember: parsing HTML on every redraw would be wasted work.
    val text = remember(html, linkColor) {
        AnnotatedString.fromHtml(html, linkStyles = TextLinkStyles(SpanStyle(color = linkColor)))
    }
    // rememberSaveable: still expanded after scrolling it out of view and back.
    var expanded by rememberSaveable { mutableStateOf(false) }
    var isCut by remember { mutableStateOf(false) }

    Column(modifier) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else COLLAPSED_LINES,
            overflow = TextOverflow.Ellipsis,
            // Only the finished layout knows whether the text fits in the lines it got.
            onTextLayout = { isCut = it.hasVisualOverflow },
        )
        if (isCut || expanded) {
            TextButton(onClick = { expanded = !expanded }) {
                Text(stringResource(if (expanded) R.string.show_less else R.string.show_more))
            }
        }
    }
}
