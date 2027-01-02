package dev.mache.player.data.extractor

import dev.mache.player.domain.isShort
import dev.mache.player.domain.model.Channel
import dev.mache.player.domain.model.Stream
import dev.mache.player.domain.model.Video
import dev.mache.player.domain.model.VideoItem
import dev.mache.player.domain.withoutShorts
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.HttpResponseException
import org.schabi.newpipe.extractor.exceptions.ParsingException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Description
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import org.schabi.newpipe.extractor.stream.Stream as NewPipeStream

// The only place NewPipe types turn into our own. Keep NewPipe imports inside this package.

/**
 * Converts NewPipe's [StreamInfo] into our [Video].
 * NewPipe uses -1 / 0 for "unknown" numbers; those become null here so callers can't mistake them for real values.
 */
internal fun StreamInfo.toVideo(): Video = Video(
    id = id,
    title = name,
    channel = Channel(
        url = uploaderUrl.orEmpty(),
        name = uploaderName.orEmpty(),
        avatarUrl = uploaderAvatars.largestUrl(),
    ),
    duration = duration.takeIf { it > 0 }?.seconds,
    viewCount = viewCount.takeIf { it >= 0 },
    uploadDate = uploadDate?.instant,
    description = description?.toHtml().orEmpty(),
    thumbnailUrl = thumbnails.largestUrl(),
    streams = (videoStreams + videoOnlyStreams).filter { it.isPlainFile() }.map { it.toStream() } +
        audioStreams.filter { it.isPlainFile() }.map { it.toStream() },
    isShort = isShort(url, isShortFormContent),
    related = relatedItems.orEmpty().toVideoItems(),
)

/**
 * Maps any error thrown while loading to one of our four [ExtractionError] kinds.
 * Order matters: [AgeRestrictedContentException] is a subclass of [ContentNotAvailableException].
 * Bot checks count as Network because waiting and retrying is the fix.
 */
internal fun Throwable.toExtractionError(): ExtractionError = when (this) {
    is AgeRestrictedContentException -> ExtractionError.AgeRestricted(this)
    is ContentNotAvailableException -> ExtractionError.Unavailable(this)
    is IOException,
    is HttpResponseException,
    is ReCaptchaException,
    is SignInConfirmNotBotException,
    -> ExtractionError.Network(this)
    else -> ExtractionError.Unknown(this)
}

// Keeps Streams that are a direct link to one file, which the player can open as-is.
// ponytail: plain-URL Streams only; DASH/HLS (Livestreams, some long Videos) skipped until playback needs them.
private fun NewPipeStream.isPlainFile() = isUrl && deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP

/** NewPipe keeps muxed and video-only Streams in one class; [VideoStream.isVideoOnly] tells them apart. */
private fun VideoStream.toStream() = Stream(
    url = content,
    kind = if (isVideoOnly()) Stream.Kind.VIDEO_ONLY else Stream.Kind.MUXED,
    height = heightFrom(getResolution()),
    bitrate = bitrate.coerceAtLeast(0),
    mimeType = format?.mimeType,
)

private fun AudioStream.toStream() = Stream(
    url = content,
    kind = Stream.Kind.AUDIO_ONLY,
    height = null,
    bitrate = averageBitrate.coerceAtLeast(0),
    mimeType = format?.mimeType,
    // The platform labels tracks only when a Video has several; no label means the original sound.
    isOriginalAudio = audioTrackType == null || audioTrackType == AudioTrackType.ORIGINAL,
)

// Height comes from the resolution label ("1080p60" -> 1080). VideoStream.getHeight() reads
// internal metadata that isn't always set, while the label always is.
private val RESOLUTION_HEIGHT = Regex("""^(\d+)p""")

private fun heightFrom(resolution: String): Int? =
    RESOLUTION_HEIGHT.find(resolution)?.groupValues?.get(1)?.toInt()

/**
 * Converts any list the platform sends (search results, related Videos) into our [VideoItem]s:
 * only Videos, no Shorts (SPEC "Shorts filter"), and each Video once, because Compose lists crash on
 * a repeated ID. An item whose link can't be read is skipped, so it doesn't take the whole list down.
 */
internal fun List<InfoItem>.toVideoItems(): List<VideoItem> =
    filterIsInstance<StreamInfoItem>()
        .mapNotNull { item -> videoIdFrom(item.url)?.let(item::toVideoItem) }
        .withoutShorts()
        .distinctBy { it.id }

/** The Video ID in a platform link, or null if it isn't a link to a Video. Needs no network. */
private fun videoIdFrom(url: String): String? =
    try {
        ServiceList.YouTube.streamLHFactory.getId(url)
    } catch (e: ParsingException) {
        null
    }

/**
 * Converts a search (or other list) item into our [VideoItem]. [id] comes from the caller,
 * which parses it from the item's URL with the service's link handler.
 */
internal fun StreamInfoItem.toVideoItem(id: String): VideoItem = VideoItem(
    id = id,
    title = name,
    channel = Channel(url = uploaderUrl.orEmpty(), name = uploaderName.orEmpty()),
    duration = duration.takeIf { it > 0 }?.seconds,
    viewCount = viewCount.takeIf { it >= 0 },
    uploadDate = uploadDate?.instant,
    thumbnailUrl = thumbnails.largestUrl(),
    isShort = isShort(url, isShortFormContent),
    isLive = streamType == StreamType.LIVE_STREAM || streamType == StreamType.AUDIO_LIVE_STREAM,
)

/**
 * The description as HTML, which is what the platform usually sends. Plain text gets its special
 * characters escaped and its line breaks turned into tags, so the screen can treat all of them alike.
 */
private fun Description.toHtml(): String = when (type()) {
    Description.Type.PLAIN_TEXT -> content()
        .replace("&", "&amp;") // First, or it would escape the other two again.
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "<br>")
    else -> content()
}

/** The biggest version's URL: thumbnails and avatars look sharpest with it. */
private fun List<Image>.largestUrl(): String? = maxByOrNull { it.height }?.url
