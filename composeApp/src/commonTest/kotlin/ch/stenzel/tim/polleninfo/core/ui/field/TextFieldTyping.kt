package ch.stenzel.tim.polleninfo.core.ui.field

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot

/**
 * Replaces the field's text as typing would. A field edits its state inside a snapshot that is then
 * applied, which is what `snapshotFlow` observes; a plain write to the global snapshot outside
 * composition would stay unseen in a test, where nothing sends the apply notifications.
 */
fun TextFieldState.type(text: String) {
    Snapshot.withMutableSnapshot { setTextAndPlaceCursorAtEnd(text) }
}
