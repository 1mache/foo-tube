package dev.mache.player.playback

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.util.EventLogger
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import dagger.hilt.android.AndroidEntryPoint
import dev.mache.player.BuildConfig
import dev.mache.player.MainActivity
import dev.mache.player.data.extractor.VideoSource
import dev.mache.player.domain.StreamPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Owns the app's one ExoPlayer and keeps it playing in the background.
 *
 * [MediaSessionService] does the heavy lifting: while something plays it runs as a foreground
 * service with the media notification, and the session drives lock-screen controls. The UI never
 * touches the player directly; it connects through a MediaController.
 * Media3 guide: https://developer.android.com/media/media3/session/background-playback
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var resolver: PlaybackResolver
    @Inject lateinit var videoSource: VideoSource

    // Lazy because Hilt fills in videoSource only in onCreate.
    private val linkSwapper by lazy { StreamLinkSwapper(videoSource) }

    // Main dispatcher: the session and player must be used from the main thread.
    // Network work inside resolve() moves to IO by itself.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var session: MediaSession? = null

    @OptIn(UnstableApi::class) // setMediaSourceFactory and DefaultMediaSourceFactory are "may change" APIs.
    override fun onCreate() {
        super.onCreate()
        // Debug builds log every download (tag NetDebug) to chase playback bugs; release builds don't.
        val networkFactory = DefaultDataSource.Factory(this)
            .apply { if (BuildConfig.DEBUG) setTransferListener(NetworkDebugLogger()) }
        // Small bounded requests avoid the platform's speed limit, which froze playback. Each one
        // moves to a new link if the platform refuses the current one.
        val dataSourceFactory = DataSource.Factory {
            ChunkedDataSource(RefusedStreamDataSource(networkFactory.createDataSource(), linkSwapper))
        }
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(MergingMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory)))
            // true = handle audio focus: pause for calls, duck for navigation prompts.
            .setAudioAttributes(MEDIA_AUDIO, true)
            // Pause when headphones are unplugged instead of blasting from the speaker.
            .setHandleAudioBecomingNoisy(true)
            // Keep the CPU and Wi-Fi awake while playing, so streaming survives the screen turning off.
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
        // Debug builds only: Media3's built-in logger (tag EventLogger). Logs BUFFERING/READY with the
        // playback position and load errors, so freezes line up with the NetDebug download lines.
        // https://developer.android.com/media/media3/exoplayer/debug-logging
        if (BuildConfig.DEBUG) player.addAnalyticsListener(EventLogger())
        player.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                player.currentMediaItem?.let { resolver.forget(it.mediaId) }
            }
        })
        session = MediaSession.Builder(this, player)
            .setCallback(ResolvingCallback())
            .setSessionActivity(openAppIntent())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        resolver.clear()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    /**
     * Tapping the notification reopens the app on the player (user story 6); singleTop in the
     * manifest reuses the open activity.
     */
    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_PLAYER, true),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /**
     * Controllers send MediaItems that carry only a Video ID; Media3 strips URIs on the way in.
     * Here each ID becomes a playable MediaItem. setMediaItems routes through this too.
     * Docs: https://developer.android.com/media/media3/session/control-playback
     */
    @OptIn(UnstableApi::class) // MediaSession.sendError and SessionError are "may change" APIs.
    private inner class ResolvingCallback : MediaSession.Callback {

        /** Lets our own screen send [SET_PREFERENCE]. Other apps' controllers get the usual commands. */
        override fun onConnectAsync(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaSession.ConnectionResult> {
            val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
            if (controller.packageName == packageName) {
                result.setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon().add(SET_PREFERENCE).build(),
                )
            }
            return Futures.immediateFuture(result.build())
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand != SET_PREFERENCE) return super.onCustomCommand(session, controller, customCommand, args)
            changePreference(session.player, args.toStreamPreference())
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            val result = SettableFuture.create<List<MediaItem>>()
            scope.launch {
                try {
                    result.set(
                        mediaItems.map { item ->
                            resolver.resolve(item.mediaId).toPlayableItem()
                        },
                    )
                } catch (e: CancellationException) {
                    result.cancel(false)
                    throw e
                } catch (e: Exception) {
                    // ExtractionError or NoPlayableStreamException. Our screen reads the reason from
                    // the resolver; this tells other controllers, e.g. Bluetooth or a watch.
                    Log.w(TAG, "Could not resolve ${mediaItems.map { it.mediaId }}", e)
                    mediaSession.sendError(SessionError(SessionError.ERROR_UNKNOWN, e.message ?: "Playback failed"))
                    result.setException(e)
                }
            }
            return result
        }
    }

    /** Plays the current Video from other Streams, at the same position. */
    private fun changePreference(player: Player, preference: StreamPreference) {
        // For a moment after a lookup the resolver is already at the new Video and the player isn't.
        val resolvedId = (resolver.state.value as? PlaybackState.Ready)?.playback?.video?.id
        if (resolvedId == null || resolvedId != player.currentMediaItem?.mediaId) return
        resolver.changePreference(preference)?.let { player.swapCurrentItem(it.toPlayableItem()) }
    }

    /** The MediaItem for the player. Its links are registered, so refused ones get replaced. */
    private fun ResolvedPlayback.toPlayableItem(): MediaItem {
        linkSwapper.register(this)
        // Which Streams were picked: the first thing to check in a playback bug.
        if (BuildConfig.DEBUG) logResolved(this)
        return toMediaItem()
    }

    /** Debug log line naming the Video and its picked Streams, e.g. to spot a wrong audio track. */
    private fun logResolved(playback: ResolvedPlayback) = Log.d(
        TAG,
        "Resolved ${playback.video.id} '${playback.video.title}'" +
            " | video: ${NetworkDebugLogger.describe(playback.streams.video)}" +
            " | audio: ${NetworkDebugLogger.describe(playback.streams.audio)}",
    )

    private companion object {
        const val TAG = "PlaybackService"

        val MEDIA_AUDIO: AudioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }
}
