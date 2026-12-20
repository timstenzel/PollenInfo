package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import platform.UIKit.UIAccessibilityTraitButton
import platform.UIKit.UIAccessibilityTraitNotEnabled
import platform.UIKit.UIAction
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeCustom
import platform.UIKit.UIColor
import platform.UIKit.UIContextMenuConfigurationElementOrderFixed
import platform.UIKit.UIMenu
import platform.UIKit.UIMenuElementState
import platform.UIKit.accessibilityLabel
import platform.UIKit.accessibilityTraits
import platform.UIKit.accessibilityValue

/**
 * The field as drawn by [content], under an invisible native button of its size that opens the iOS
 * pull-down menu: one entry per option in their order, [selected] ticked, rebuilt when the options,
 * their texts or the selection change. The button is laid over Compose's canvas (`placedAsOverlay`)
 * so the field shows through it; Compose's hit testing still decides whether a tap reaches it, so a
 * glass bar over the field keeps its taps. VoiceOver reads the button, labelled [label] with
 * [value], and the field's own words are hidden from it, so the control is announced once.
 */
@OptIn(ExperimentalComposeUiApi::class)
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
    val currentOptions by rememberUpdatedState(options)
    val currentOnSelected by rememberUpdatedState(onSelected)
    val labels = options.map(optionText)
    val selectedIndex = options.indexOf(selected)
    val menu = remember(labels, selectedIndex) {
        UIMenu.menuWithChildren(
            labels.mapIndexed { index, text ->
                UIAction.actionWithTitle(title = text, image = null, identifier = null) { _ ->
                    currentOptions.getOrNull(index)?.let(currentOnSelected)
                }.apply {
                    state = if (index == selectedIndex) {
                        UIMenuElementState.UIMenuElementStateOn
                    } else {
                        UIMenuElementState.UIMenuElementStateOff
                    }
                }
            },
        )
    }
    val button = remember {
        UIButton.buttonWithType(UIButtonTypeCustom).apply {
            backgroundColor = UIColor.clearColor
            showsMenuAsPrimaryAction = true
            // Entries top to bottom as listed, wherever the menu opens.
            preferredMenuElementOrder = UIContextMenuConfigurationElementOrderFixed
        }
    }
    val tint = MaterialTheme.colorScheme.primary.toUIColor()

    Box(modifier) {
        Box(Modifier.clearAndSetSemantics {}) {
            content(false, Modifier)
        }
        UIKitView(
            factory = { button },
            modifier = Modifier.matchParentSize(),
            update = {
                it.menu = menu
                it.enabled = enabled
                it.tintColor = tint
                it.accessibilityLabel = label
                it.accessibilityValue = value
                it.accessibilityTraits = if (enabled) {
                    UIAccessibilityTraitButton
                } else {
                    UIAccessibilityTraitButton or UIAccessibilityTraitNotEnabled
                }
            },
            properties = UIKitInteropProperties(isNativeAccessibilityEnabled = true, placedAsOverlay = true),
        )
    }
}
