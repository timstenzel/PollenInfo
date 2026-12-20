package ch.stenzel.tim.polleninfo.core.ui.platform

import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.dialog.DialogTone

/** What an answer of a native alert does, which decides how the platform shows it. */
internal enum class AlertActionRole {
    /** An answer without loss, in the tint colour. */
    Default,

    /** An answer that deletes or discards something, in red. */
    Destructive,

    /** The answer that backs out, in the platform's cancel place. */
    Cancel,
}

/** One answer of a native alert: its [label] and its [role]. */
internal data class AlertAction(val label: String, val role: AlertActionRole)

/** How a native alert is shown: a centred alert, or a sheet of choices from the bottom edge. */
internal enum class AlertStyle { Alert, Sheet }

/**
 * A native alert or action sheet, independent of the platform: [title], [message] (none in a sheet
 * that needs no explanation) and the [actions] in order, shown as [style]. The platform side only
 * translates it; which answer gets which role is decided here.
 */
internal data class AlertSpec(
    val title: String,
    val message: String?,
    val actions: List<AlertAction>,
    val style: AlertStyle = AlertStyle.Alert,
)

/** The index of the confirm answer in a [confirmAlertSpec]. */
internal const val CONFIRM_ACTION_INDEX = 0

/** The index of the dismiss answer in a [confirmAlertSpec]. */
internal const val DISMISS_ACTION_INDEX = 1

/**
 * The alert of a confirmation question: the confirm answer first, then the dismiss answer as the one
 * [AlertActionRole.Cancel]. The confirm answer is [AlertActionRole.Destructive] when something is
 * deleted ([DialogTone.Destructive]) or lost ([PillButtonStyle.Danger], the red button of the Meadow
 * dialog, e.g. discarding changes), else [AlertActionRole.Default].
 */
internal fun confirmAlertSpec(
    tone: DialogTone,
    confirmStyle: PillButtonStyle,
    title: String,
    text: String,
    confirmLabel: String,
    dismissLabel: String,
): AlertSpec {
    val destructive = tone == DialogTone.Destructive || confirmStyle == PillButtonStyle.Danger
    return AlertSpec(
        title = title,
        message = text,
        actions = listOf(
            AlertAction(confirmLabel, if (destructive) AlertActionRole.Destructive else AlertActionRole.Default),
            AlertAction(dismissLabel, AlertActionRole.Cancel),
        ),
    )
}

/**
 * Put before the current option's label in a [choiceSheetSpec]: an action sheet's answers have no
 * checked state, so the mark is part of the text.
 */
internal const val CURRENT_CHOICE_MARK = "\u2713 "

/**
 * The action sheet of a choice from [options]: one [AlertActionRole.Default] answer per option, in
 * order, labelled by [optionText] — the [current] one marked with [CURRENT_CHOICE_MARK] — and one
 * [AlertActionRole.Cancel] answer last. The answer at index `i < options.size` is `options[i]`.
 */
internal fun <T> choiceSheetSpec(
    title: String,
    options: List<T>,
    current: T,
    optionText: (T) -> String,
    cancelLabel: String,
): AlertSpec = AlertSpec(
    title = title,
    message = null,
    actions = options.map { option ->
        val label = optionText(option)
        AlertAction(if (option == current) CURRENT_CHOICE_MARK + label else label, AlertActionRole.Default)
    } + AlertAction(cancelLabel, AlertActionRole.Cancel),
    style = AlertStyle.Sheet,
)
