package dev.mache.player.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import dev.mache.player.R

/**
 * Root Composable: everything the user sees starts here.
 *
 * Step 0 placeholder. Step 4 replaces the body with the app shell
 * (custom theme, bottom navigation, top-bar search).
 */
@Composable
fun FooTubeApp() {
    MaterialTheme {
        // Surface paints the theme's background color; without it the window stays blank.
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.hello),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
        }
    }
}

/** Renders in Android Studio's Design/Split view without running the app. */
@Preview(showBackground = true)
@Composable
private fun FooTubeAppPreview() {
    FooTubeApp()
}
