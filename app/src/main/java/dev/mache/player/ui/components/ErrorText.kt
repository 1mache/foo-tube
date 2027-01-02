package dev.mache.player.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import dev.mache.player.R
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.NoPlayableStreamException

/** Why loading failed, in words for the user (user story 12). */
@Composable
fun errorText(error: Exception): String = stringResource(
    when (error) {
        is ExtractionError -> messageFor(error)
        is NoPlayableStreamException -> R.string.error_no_playable_stream
        else -> R.string.error_unknown
    },
)

/** One message per kind. [ExtractionError] is sealed, so a new kind won't compile until handled here. */
@StringRes
private fun messageFor(error: ExtractionError): Int = when (error) {
    is ExtractionError.Unavailable -> R.string.error_unavailable
    is ExtractionError.AgeRestricted -> R.string.error_age_restricted
    is ExtractionError.Network -> R.string.error_network
    is ExtractionError.Unknown -> R.string.error_unknown
}
