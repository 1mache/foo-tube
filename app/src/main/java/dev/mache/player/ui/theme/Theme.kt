package dev.mache.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * The app's colors, dark unless [darkTheme] is false (user story 24). The setting that flips it
 * comes in step 12.
 *
 * Screens read colors by role (`MaterialTheme.colorScheme.background`), never by value, so the
 * same screen works in both themes.
 */
@Composable
fun FooTubeTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}

// Neutral greys, so thumbnails are the only color on screen. Any role left out keeps Material's
// purple-tinted default: before using a new one (e.g. tertiary), set it in both schemes.

private val DarkColors = darkColorScheme(
    // Accents: buttons, progress spinner, text cursor, focused field.
    primary = Color(0xFFF1F1F1),
    onPrimary = Color(0xFF0F0F0F),
    // The selected bottom tab: its label, then the pill behind its icon.
    secondary = Color(0xFFF1F1F1),
    onSecondary = Color(0xFF0F0F0F),
    secondaryContainer = Color(0xFF3A3A3A),
    onSecondaryContainer = Color(0xFFF1F1F1),
    background = Color(0xFF0A0A0A),
    onBackground = Color(0xFFF1F1F1),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF1F1F1),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFAAAAAA),
    // Raised areas, from lowest to highest: bars, cards, menus, dialogs.
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF101010),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF1E1E1E),
    surfaceContainerHighest = Color(0xFF2A2A2A),
    outline = Color(0xFF717171),
    outlineVariant = Color(0xFF333333),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F0F0F),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF0F0F0F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E0E0),
    onSecondaryContainer = Color(0xFF0F0F0F),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F0F0F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F0F0F),
    surfaceVariant = Color(0xFFE6E6E6),
    onSurfaceVariant = Color(0xFF606060),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F8F8),
    surfaceContainer = Color(0xFFF2F2F2),
    surfaceContainerHigh = Color(0xFFECECEC),
    surfaceContainerHighest = Color(0xFFE6E6E6),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0xFFD0D0D0),
)
