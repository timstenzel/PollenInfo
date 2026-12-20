package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * The native iOS action sheet of a choice, built from [choiceSheetSpec]: every option, the current
 * one with a check mark, and Cancel last (also what a tap beside the sheet gives).
 */
@Composable
internal actual fun <T> PlatformChoiceDialog(
    title: String,
    options: List<T>,
    current: T,
    optionText: @Composable (T) -> String,
    cancelLabel: String,
    onSelected: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val labels = options.map { optionText(it) }
    val spec = choiceSheetSpec(title, options.indices.toList(), options.indexOf(current), { labels[it] }, cancelLabel)
    val currentOptions by rememberUpdatedState(options)
    val currentOnSelected by rememberUpdatedState(onSelected)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    NativeAlert(spec) { index ->
        if (index in currentOptions.indices) currentOnSelected(currentOptions[index]) else currentOnDismiss()
    }
}
