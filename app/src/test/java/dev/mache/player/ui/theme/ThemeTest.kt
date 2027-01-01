package dev.mache.player.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Theme (user story 24): dark by default, with a light option, readable in both.
 * Checks what the colors must achieve rather than exact values, so a shade can be tuned freely.
 */
@RunWith(AndroidJUnit4::class)
class ThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun darkIsTheDefault() {
        val colors = colorsOf { content -> FooTubeTheme(content = content) }

        // Luminance: 0 is black, 1 is white.
        assertTrue("background ${colors.background}", colors.background.luminance() < 0.02f)
    }

    @Test
    fun lightOptionHasALightBackground() {
        val colors = colorsOf { content -> FooTubeTheme(darkTheme = false, content = content) }

        assertTrue("background ${colors.background}", colors.background.luminance() > 0.8f)
    }

    @Test
    fun darkTextIsReadable() {
        assertReadable(colorsOf { content -> FooTubeTheme(content = content) })
    }

    @Test
    fun lightTextIsReadable() {
        assertReadable(colorsOf { content -> FooTubeTheme(darkTheme = false, content = content) })
    }

    @Test
    fun darkColorsAreNeutral() {
        assertNeutral(colorsOf { content -> FooTubeTheme(content = content) })
    }

    @Test
    fun lightColorsAreNeutral() {
        assertNeutral(colorsOf { content -> FooTubeTheme(darkTheme = false, content = content) })
    }

    /** Renders [theme] and returns the colors a screen inside it would see. */
    private fun colorsOf(theme: @Composable (content: @Composable () -> Unit) -> Unit): ColorScheme {
        lateinit var colors: ColorScheme
        composeRule.setContent { theme { colors = MaterialTheme.colorScheme } }
        composeRule.waitForIdle()
        return colors
    }

    /** Main and secondary text (Video titles, the line under them) must both meet the minimum. */
    private fun assertReadable(colors: ColorScheme) {
        listOf(colors.onBackground, colors.onSurfaceVariant).forEach { text ->
            val contrast = contrast(text, colors.background)
            assertTrue("$text on ${colors.background} is $contrast:1", contrast >= MIN_CONTRAST)
        }
    }

    /**
     * Grey means equal red, green and blue. Catches a role we forgot to set, which would silently
     * keep Material's purple. Lists the roles our screens and the top and bottom bars use.
     */
    private fun assertNeutral(colors: ColorScheme) {
        val roles = mapOf(
            "background" to colors.background,
            "surface" to colors.surface,
            "surfaceContainer" to colors.surfaceContainer,
            "onSurfaceVariant" to colors.onSurfaceVariant,
            "primary" to colors.primary,
            "secondary" to colors.secondary,
            "secondaryContainer" to colors.secondaryContainer,
            "outline" to colors.outline,
        )
        val tinted = roles.filterValues { it.red != it.green || it.green != it.blue }
        assertEquals("roles with a tint", emptyMap<String, Color>(), tinted)
    }

    /** WCAG contrast ratio: 1 (same color) to 21 (black on white). */
    private fun contrast(a: Color, b: Color): Float {
        val (darker, lighter) = listOf(a.luminance(), b.luminance()).sorted()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        /** WCAG AA for normal-size text: https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum */
        const val MIN_CONTRAST = 4.5f
    }
}
