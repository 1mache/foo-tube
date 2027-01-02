package dev.mache.player.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.Test
import org.junit.runner.RunWith

/** Step 5: what tapping a Video does to the player. Robolectric, because MediaItem uses Android classes. */
@RunWith(AndroidJUnit4::class)
class PlayVideoTest {

    @Test
    fun startsAVideoWhenNothingIsLoaded() {
        val player = player(loaded = null, state = Player.STATE_IDLE)

        player.playVideo("a")

        assertStarted(player, "a")
    }

    /** Otherwise the old Video plays on until the new one is looked up, or for good if that fails. */
    @Test
    fun stopsTheOldVideoBeforeStartingAnother() {
        val player = player(loaded = "a", state = Player.STATE_READY)

        player.playVideo("b")

        verifyOrder {
            player.clearMediaItems()
            player.setMediaItem(match<MediaItem> { it.mediaId == "b" })
        }
        assertStarted(player, "b")
    }

    @Test
    fun theVideoAlreadyPlayingCarriesOn() {
        val player = player(loaded = "a", state = Player.STATE_READY)

        player.playVideo("a")

        assertCarriesOn(player)
    }

    /** E.g. an impatient second tap. */
    @Test
    fun aVideoStillLoadingIsNotStartedOver() {
        val player = player(loaded = "a", state = Player.STATE_BUFFERING)

        player.playVideo("a")

        assertCarriesOn(player)
    }

    @Test
    fun aFinishedVideoStartsOver() {
        val player = player(loaded = "a", state = Player.STATE_ENDED)

        player.playVideo("a")

        assertStarted(player, "a")
    }

    /** ExoPlayer goes idle after an error, so this is also how retry works after one mid-playback. */
    @Test
    fun aVideoThatBrokeDownStartsOver() {
        val player = player(loaded = "a", state = Player.STATE_IDLE)

        player.playVideo("a")

        assertStarted(player, "a")
    }

    /** relaxed: calls without a set answer do nothing. */
    private fun player(loaded: String?, state: Int) = mockk<Player>(relaxed = true) {
        every { currentMediaItem } returns loaded?.let { MediaItem.Builder().setMediaId(it).build() }
        every { playbackState } returns state
    }

    private fun assertStarted(player: Player, videoId: String) = verifyOrder {
        player.setMediaItem(match<MediaItem> { it.mediaId == videoId })
        player.prepare()
        player.play()
    }

    /** Nothing reloaded, and a paused Video resumes: tapping a Video means "play this". */
    private fun assertCarriesOn(player: Player) {
        verify(exactly = 0) { player.clearMediaItems() }
        verify(exactly = 0) { player.setMediaItem(any<MediaItem>()) }
        verify { player.play() }
    }

    // --- Changing Streams mid-Video ---

    @Test
    fun swappingStreamsKeepsTheQueueAndThePosition() {
        var position = 65_000L
        val player = mockk<Player>(relaxed = true) {
            every { currentMediaItemIndex } returns 2
            every { currentPosition } answers { position }
            // As in ExoPlayer: the new item starts from the beginning.
            every { replaceMediaItem(any(), any()) } answers { position = 0 }
        }
        val other = MediaItem.fromUri("https://example.com/360p")

        player.swapCurrentItem(other)

        verifyOrder {
            player.replaceMediaItem(2, other)
            player.seekTo(2, 65_000L)
        }
    }

    /** A paused Video must stay paused. */
    @Test
    fun swappingStreamsDoesNotStartPlayback() {
        val player = player(loaded = "a", state = Player.STATE_READY)

        player.swapCurrentItem(MediaItem.fromUri("https://example.com/360p"))

        verify(exactly = 0) { player.play() }
        verify(exactly = 0) { player.playWhenReady = any() }
    }

    /** After an error the player is idle and needs a push: a lower quality may be the way out. */
    @Test
    fun swappingStreamsRecoversFromAnError() {
        val player = player(loaded = "a", state = Player.STATE_IDLE)

        player.swapCurrentItem(MediaItem.fromUri("https://example.com/360p"))

        verify { player.prepare() }
    }
}
