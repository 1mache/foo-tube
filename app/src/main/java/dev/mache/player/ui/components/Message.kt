package dev.mache.player.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.mache.player.R

/** A centered line of text, with a retry button under it when [onRetry] is given. */
@Composable
fun Message(text: String, onRetry: (() -> Unit)? = null) {
    Centered(Modifier.padding(24.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text)
            onRetry?.let { Button(onClick = it, modifier = Modifier.padding(top = 12.dp)) { Text(stringResource(R.string.retry)) } }
        }
    }
}

/** Centers [content] horizontally across the full width. */
@Composable
fun Centered(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { content() }
}
