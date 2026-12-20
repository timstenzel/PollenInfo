package ch.stenzel.tim.polleninfo.core.ui.selection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.ui.platform.MenuAnchorStyle
import ch.stenzel.tim.polleninfo.core.ui.platform.PlatformMenuAnchor

/**
 * A compact dropdown as a pill (Figma "StationDropdown"): [icon], the chosen [value] and an arrow on
 * the raised surface, opening a menu of [options]. For a choice that sits in a row with other
 * controls, where a full-width text field would not fit.
 *
 * The [label] has no place in the pill, so it is what a screen reader names the control, with
 * [value] as its state. The menu is the platform's ([PlatformMenuAnchor]): Material's on Android,
 * the iOS pull-down menu with [selected] ticked on the iPhone.
 */
@Composable
fun <T> DropdownPill(
    label: String,
    value: String,
    options: List<T>,
    selected: T?,
    optionText: (T) -> String,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.LocationOn,
) {
    PlatformMenuAnchor(
        label = label,
        value = value,
        options = options,
        selected = selected,
        optionText = optionText,
        onSelected = onSelected,
        style = MenuAnchorStyle.Dropdown,
        modifier = modifier,
    ) { _, anchor ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), CircleShape)
                .then(anchor)
                .padding(start = 12.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
