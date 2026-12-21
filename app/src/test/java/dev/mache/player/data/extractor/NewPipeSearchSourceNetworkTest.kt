package dev.mache.player.data.extractor

import dev.mache.player.NetworkTest
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category

/**
 * Talks to the real platform: run with `-PnetworkTests`. Also the SPEC's open check for step 3:
 * Shorts must not reach search results.
 */
@Category(NetworkTest::class)
class NewPipeSearchSourceNetworkTest {

    private val source = NewPipeSearchSource(OkHttpDownloader(OkHttpClient()))

    @Test
    fun `search returns Videos and a second page`() = runBlocking {
        val first = source.search("big buck bunny")

        assertTrue(first.items.isNotEmpty())
        assertTrue(first.items.all { it.id.isNotBlank() && it.title.isNotBlank() })
        val token = first.next
        assertNotNull(token)
        assertTrue(source.nextPage("big buck bunny", token!!).items.isNotEmpty())
    }

    @Test
    fun `search results contain no Shorts`() = runBlocking {
        // A query that pulls in plenty of short-form content. Passing only proves that what the
        // extractor marks as a Short is dropped; whether it marks every Short is checked by hand
        // during step 3 and recorded in SPEC "Shorts filter".
        val page = source.search("shorts funny cat")

        assertFalse(page.items.any { it.isShort })
    }

    @Test
    fun `suggestions come back for a partial query`() = runBlocking {
        assertTrue(source.suggestions("big buck").isNotEmpty())
    }
}
