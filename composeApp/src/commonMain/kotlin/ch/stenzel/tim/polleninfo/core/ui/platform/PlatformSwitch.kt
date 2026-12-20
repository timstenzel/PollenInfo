package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * An on/off switch in the platform's own form. Android: Material's `Switch`. iOS: an iOS-style
 * switch drawn in Compose in the Meadow colours — `primary` track when on, `surfaceContainerHighest`
 * when off, a white round thumb with a shadow sliding between the ends — not UIKit's `UISwitch`, so
 * it scrolls and sits under the glass bars like any Compose content.
 *
 * With [onCheckedChange] the switch is its own `Role.Switch` toggle; `null` when the row around it is
 * `toggleable` itself, so the switch only shows the state and takes no clicks or focus of its own.
 */
@Composable
internal expect fun PlatformSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
)
