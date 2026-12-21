package dev.mache.player.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.mache.player.R
import dev.mache.player.data.extractor.ExtractionError
import dev.mache.player.domain.model.VideoItem
import dev.mache.player.ui.components.VideoCard

/**
 * Search (user stories 17–21): a field with suggestions while it has focus, and below it the
 * results with their loading, empty and error states. Only draws [viewModel]'s state and forwards
 * taps; the logic lives in [SearchViewModel].
 *
 * @param onPlay called with a Video's ID when its card is tapped.
 */
@Composable
fun SearchScreen(viewModel: SearchViewModel, onPlay: (videoId: String) -> Unit, modifier: Modifier = Modifier) {
    // collectAsStateWithLifecycle stops collecting while the app is in the background.
    val query by viewModel.query.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    // Pure UI state (is the keyboard up?), so it lives here, not in the ViewModel.
    var fieldFocused by remember { mutableStateOf(false) }

    // Submitting hides the keyboard, which also hides the suggestions.
    val submit = { text: String ->
        focusManager.clearFocus()
        viewModel.search(text)
    }

    Column(modifier = modifier.fillMaxSize().safeDrawingPadding()) {
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text(stringResource(R.string.search_hint)) },
            singleLine = true,
            // The keyboard shows a search key; pressing it submits.
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit(query) }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .onFocusChanged { fieldFocused = it.isFocused },
        )
        if (fieldFocused && suggestions.isNotEmpty()) {
            Suggestions(suggestions, onPick = submit)
        } else {
            Results(state, onPlay = onPlay, onRetry = viewModel::retry, onLoadMore = viewModel::loadMore)
        }
    }
}

/** Tappable list of completions; tapping one searches for it right away. */
@Composable
private fun Suggestions(suggestions: List<String>, onPick: (String) -> Unit) {
    LazyColumn {
        items(suggestions) { suggestion ->
            Text(
                text = suggestion,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPick(suggestion) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

/** The area under the field: one layout per [SearchUiState]. */
@Composable
private fun Results(
    state: SearchUiState,
    onPlay: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    when (state) {
        SearchUiState.Idle -> Message(stringResource(R.string.search_idle))
        SearchUiState.Loading -> Centered { CircularProgressIndicator() }
        SearchUiState.Empty -> Message(stringResource(R.string.search_empty))
        is SearchUiState.Error -> Message(errorText(state.error), onRetry = onRetry)
        is SearchUiState.Results -> ResultList(state, onPlay, onLoadMore)
    }
}

/** Scrolling list of Video cards that asks for the next page when its end comes into view. */
@Composable
private fun ResultList(state: SearchUiState.Results, onPlay: (String) -> Unit, onLoadMore: () -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.items, key = VideoItem::id) { item -> VideoCard(item, onClick = onPlay) }
        // Footer: a spinner while more loads, or retry after a failed page.
        when {
            state.loadMoreError != null -> item {
                Message(errorText(state.loadMoreError), onRetry = onLoadMore)
            }
            state.canLoadMore -> item {
                // LazyColumn composes this footer only once it's about to scroll into view, so that is
                // the "user reached the end" signal. The ViewModel ignores repeat calls while loading.
                LaunchedEffect(state.items.size) { onLoadMore() }
                Centered(Modifier.padding(16.dp)) { CircularProgressIndicator() }
            }
        }
    }
}

/** A centered line of text, with a retry button under it when [onRetry] is given. */
@Composable
private fun Message(text: String, onRetry: (() -> Unit)? = null) {
    Centered(Modifier.padding(24.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text)
            onRetry?.let { Button(onClick = it, modifier = Modifier.padding(top = 12.dp)) { Text(stringResource(R.string.retry)) } }
        }
    }
}

/** Centers [content] horizontally across the full width. */
@Composable
private fun Centered(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}

/** One message per error kind (user story 12). Sealed class, so a new kind won't compile until handled here. */
@Composable
private fun errorText(error: ExtractionError): String = stringResource(
    when (error) {
        is ExtractionError.Unavailable -> R.string.error_unavailable
        is ExtractionError.AgeRestricted -> R.string.error_age_restricted
        is ExtractionError.Network -> R.string.error_network
        is ExtractionError.Unknown -> R.string.error_unknown
    },
)
