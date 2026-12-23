package ch.stenzel.tim.polleninfo.core.ui.field

import androidx.compose.ui.focus.FocusRequester

/**
 * One typed field's place in a form's order: its [own] focus and that of the fields before and after
 * it, `null` at the form's ends. Given to a [MeadowTextField], it puts the iPhone's "previous field"
 * and "next field" buttons above the keyboard.
 */
class FieldStep(
    val own: FocusRequester,
    val previous: FocusRequester?,
    val next: FocusRequester?,
)

/** The steps of a form with [count] typed fields, in the order they are filled in. */
fun fieldSteps(count: Int): List<FieldStep> {
    val requesters = List(count) { FocusRequester() }
    return requesters.mapIndexed { index, own ->
        FieldStep(own, previous = requesters.getOrNull(index - 1), next = requesters.getOrNull(index + 1))
    }
}
