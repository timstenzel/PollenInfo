package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable

/**
 * A choice of one of [options] in the platform's own form, [current] marked. Android: a dialog with
 * [title], one radio button per option and a Cancel button. iOS: the native action sheet built from
 * [choiceSheetSpec] — the current option with a check mark, Cancel last. Choosing calls [onSelected],
 * backing out [onDismiss]; either once. [optionText] labels an option, [cancelLabel] the way out.
 */
@Composable
internal expect fun <T> PlatformChoiceDialog(
    title: String,
    options: List<T>,
    current: T,
    optionText: @Composable (T) -> String,
    cancelLabel: String,
    onSelected: (T) -> Unit,
    onDismiss: () -> Unit,
)
