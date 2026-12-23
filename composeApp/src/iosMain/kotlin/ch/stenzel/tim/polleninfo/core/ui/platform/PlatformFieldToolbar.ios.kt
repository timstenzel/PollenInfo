package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.PlatformImeOptions
import ch.stenzel.tim.polleninfo.core.ui.field.FieldStep
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.common_next_field
import ch.stenzel.tim.polleninfo.resources.common_previous_field
import kotlinx.cinterop.ExperimentalForeignApi
import org.jetbrains.compose.resources.stringResource
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIAction
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIImage
import platform.UIKit.UIToolbar
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.accessibilityLabel

/**
 * A `UIToolbar` as the keyboard's accessory view, with the chevrons iOS shows above a web form's
 * keyboard; the one without a field to go to is disabled. The bar is kept for as long as the field:
 * a new one would make the keyboard reload.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun rememberFieldToolbarOptions(step: FieldStep): PlatformImeOptions? {
    val previousLabel = stringResource(Res.string.common_previous_field)
    val nextLabel = stringResource(Res.string.common_next_field)
    val tint = MaterialTheme.colorScheme.primary.toUIColor()
    val toolbar = remember(step) { FieldToolbar(step) }
    SideEffect {
        toolbar.previous.accessibilityLabel = previousLabel
        toolbar.next.accessibilityLabel = nextLabel
        toolbar.view.tintColor = tint
    }
    return remember(toolbar) { PlatformImeOptions { inputAccessoryView(toolbar.view) } }
}

private class FieldToolbar(step: FieldStep) {
    val previous = chevron("chevron.up", step.previous)
    val next = chevron("chevron.down", step.next)

    @OptIn(ExperimentalForeignApi::class)
    val view = UIToolbar(frame = CGRectMake(0.0, 0.0, INITIAL_WIDTH, HEIGHT)).apply {
        autoresizingMask = UIViewAutoresizingFlexibleWidth
        // The space keeps the chevrons at the start, where iOS puts them; alone they would be centred.
        setItems(listOf(previous, next, UIBarButtonItem.flexibleSpaceItem()), animated = false)
    }

    private fun chevron(symbol: String, target: FocusRequester?) = UIBarButtonItem(
        primaryAction = UIAction.actionWithTitle(
            title = "",
            image = UIImage.systemImageNamed(symbol),
            identifier = null,
        ) { _ -> target?.requestFocus() },
    ).apply { enabled = target != null }
}

/** Any width will do: the keyboard stretches the bar to its own. */
private const val INITIAL_WIDTH = 320.0
private const val HEIGHT = 44.0
