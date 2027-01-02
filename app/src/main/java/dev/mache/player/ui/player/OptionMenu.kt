package dev.mache.player.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics

/**
 * A button showing the current choice, which opens a menu with all of them.
 *
 * @param selected the current choice, highlighted in the menu.
 * @param label how a choice is written, e.g. 720 as "720p".
 * @param description what screen readers say for the button; the label alone doesn't tell what it's for.
 * @param onSelect called with the picked choice. The menu closes by itself.
 */
@Composable
fun <T> OptionMenu(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    description: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }

    // The Box ties the menu to the button, so it opens right at it.
    Box(modifier) {
        TextButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = description }) {
            Text(label(selected))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = {
                        Text(label(option), color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Unspecified)
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                    modifier = Modifier.semantics { this.selected = isSelected },
                )
            }
        }
    }
}
