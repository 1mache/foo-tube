package dev.mache.player.playback

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource

/**
 * Marks a MediaItem whose picture and sound come from two separate Streams.
 * Stored in the MediaItem's tag, which never leaves the service process.
 */
private data class SeparateAudio(val url: String)

/**
 * Builds the MediaItem ExoPlayer plays for a resolved Video.
 *
 * The URI is the video Stream (muxed or video-only), or the audio Stream in audio-only mode.
 * A video-only Stream gets its audio URL attached as [SeparateAudio] for [MergingMediaSourceFactory].
 * The metadata feeds the notification and lock screen.
 */
internal fun ResolvedPlayback.toMediaItem(): MediaItem {
    // selectStreams always returns at least one of the two.
    val main = checkNotNull(streams.video ?: streams.audio)
    val separateAudio = streams.audio?.takeIf { streams.video != null }
    return MediaItem.Builder()
        .setMediaId(video.id)
        .setUri(main.url)
        .setTag(separateAudio?.let { SeparateAudio(it.url) })
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(video.title)
                .setArtist(video.channel.name)
                .setArtworkUri(video.thumbnailUrl?.toUri())
                .build(),
        )
        .build()
}

/**
 * Wraps ExoPlayer's normal [MediaSource.Factory]. For a MediaItem tagged with [SeparateAudio], it
 * plays the video and audio Streams side by side as one source; anything else passes through.
 *
 * The platform serves high resolutions only as silent video-only files, so this merge is what makes
 * anything above 360p play with sound. NewPipe does the same:
 * https://github.com/TeamNewPipe/NewPipe/blob/dev/app/src/main/java/org/schabi/newpipe/player/resolver/VideoPlaybackResolver.java
 */
@OptIn(UnstableApi::class) // Custom media sources are a Media3 API marked as "may change".
internal class MergingMediaSourceFactory(
    private val default: MediaSource.Factory,
) : MediaSource.Factory by default {

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {
        val audio = mediaItem.localConfiguration?.tag as? SeparateAudio
            ?: return default.createMediaSource(mediaItem)
        return MergingMediaSource(
            // Lines up the two files' start times if they differ slightly, as NewPipe does.
            /* adjustPeriodTimeOffsets = */ true,
            default.createMediaSource(mediaItem),
            default.createMediaSource(MediaItem.fromUri(audio.url)),
        )
    }
}
