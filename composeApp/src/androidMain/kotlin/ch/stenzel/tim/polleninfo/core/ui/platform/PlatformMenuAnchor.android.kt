package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/**
 * The Material menus as before: [MenuAnchorStyle.Dropdown] a dropdown menu on the raised surface,
 * the anchor a button read as [label] with [value] as its state; [MenuAnchorStyle.Exposed] an exposed
 * dropdown menu, the anchor its `menuAnchor` (the field reads itself). [selected] is not marked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun <T> PlatformMenuAnchor(
    label: String,
    value: String,
    options: List<T>,
    selected: T?,
    optionText: (T) -> String,
    onSelected: (T) -> Unit,
    style: MenuAnchorStyle,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable (expanded: Boolean, anchor: Modifier) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    when (style) {
        MenuAnchorStyle.Dropdown -> Box(modifier) {
            content(
                expanded,
                Modifier
                    .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true }
                    .semantics(mergeDescendants = true) {
                        contentDescription = label
                        stateDescription = value
                    },
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionText(option), style = MaterialTheme.typography.bodyLarge) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        },
                    )
                }
            }
        }

        MenuAnchorStyle.Exposed -> ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (enabled) expanded = it },
            modifier = modifier,
        ) {
            content(expanded, Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled))
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(optionText(option)) },
                        onClick = {
                            onSelected(option)
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}
