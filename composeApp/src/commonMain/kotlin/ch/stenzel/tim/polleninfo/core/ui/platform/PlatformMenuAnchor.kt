package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Which Material menu a [PlatformMenuAnchor] opens on Android; iOS has one pull-down menu for both. */
internal enum class MenuAnchorStyle {
    /** A menu below a compact control, as wide as its entries (the diary's station pill). */
    Dropdown,

    /** A menu as wide as the field above it (the station fields). */
    Exposed,
}

/**
 * A choice of one of [options] from the platform's own menu, opened from a Meadow field the caller
 * draws in [content]. [content] gets whether the menu is open (to turn its arrow) and the modifier
 * that makes the field the menu's anchor, to put where the field's tap target belongs.
 *
 * Android: the Material menu of [style] — a dropdown menu, or an exposed dropdown menu — unchanged.
 * iOS: the native pull-down menu, [selected] ticked, opened by an invisible native button laid over
 * the field; the field stays as drawn, and [content]'s open flag stays false (the iOS menu's arrow
 * does not turn). VoiceOver reaches the field once, as that button, read as [label] and [value].
 *
 * [optionText] labels an entry, choosing one calls [onSelected]. When not [enabled] no menu opens.
 */
@Composable
internal expect fun <T> PlatformMenuAnchor(
    label: String,
    value: String,
    options: List<T>,
    selected: T?,
    optionText: (T) -> String,
    onSelected: (T) -> Unit,
    style: MenuAnchorStyle,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable (expanded: Boolean, anchor: Modifier) -> Unit,
)
