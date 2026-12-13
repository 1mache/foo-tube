package dev.mache.player.data.extractor

import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.ParsingException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import java.net.SocketTimeoutException

/** NewPipe errors map to our four kinds (SPEC "Boundaries"): unavailable, age-restricted, network, unknown. */
class ErrorMappingTest {

    @Test
    fun `age-restricted content maps to AgeRestricted`() {
        assertTrue(AgeRestrictedContentException("18+").toExtractionError() is ExtractionError.AgeRestricted)
    }

    @Test
    fun `missing, private and geo-blocked content map to Unavailable`() {
        listOf(
            ContentNotAvailableException("gone"),
            PrivateContentException("private"),
            GeographicRestrictionException("not in your country"),
        ).forEach { error ->
            assertTrue("$error", error.toExtractionError() is ExtractionError.Unavailable)
        }
    }

    @Test
    fun `IO failures map to Network`() {
        assertTrue(SocketTimeoutException("timeout").toExtractionError() is ExtractionError.Network)
    }

    @Test
    fun `platform bot checks map to Network, since retrying later is the fix`() {
        listOf(
            ReCaptchaException("captcha", "https://example.com"),
            SignInConfirmNotBotException("confirm you're not a bot"),
        ).forEach { error ->
            assertTrue("$error", error.toExtractionError() is ExtractionError.Network)
        }
    }

    @Test
    fun `anything else maps to Unknown`() {
        assertTrue(ParsingException("page changed").toExtractionError() is ExtractionError.Unknown)
        assertTrue(IllegalStateException("bug").toExtractionError() is ExtractionError.Unknown)
    }

    @Test
    fun `the original error is kept as the cause for logging`() {
        val original = ContentNotAvailableException("gone")

        assertSame(original, original.toExtractionError().cause)
    }
}
