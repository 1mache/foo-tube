package dev.mache.player.playback

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mache.player.domain.StreamPreference
import dev.mache.player.domain.selectStreams
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

/** What the player is told to download. Robolectric, because MediaItem uses Android classes. */
@RunWith(AndroidJUnit4::class)
class PlayableItemTest {

    /** User story 9: audio-only saves data, so the picture must not be downloaded at all. */
    @Test
    fun audioOnlyDownloadsOnlyTheSound() {
        val item = playback(StreamPreference(maxHeight = 720, audioOnly = true)).toMediaItem()

        assertEquals("audio", item.localConfiguration?.uri.toString())
        assertNull(item.localConfiguration?.tag) // The tag would name a second file.
    }

    @Test
    fun aPictureComesWithItsSeparateSound() {
        val item = playback(StreamPreference(maxHeight = 720)).toMediaItem()

        assertEquals("video-720", item.localConfiguration?.uri.toString())
        assertNotNull(item.localConfiguration?.tag)
    }

    private fun playback(preference: StreamPreference): ResolvedPlayback {
        val video = testVideo("a", streams = streamsIn(720))
        return ResolvedPlayback(video, selectStreams(video.streams, preference))
    }
}
