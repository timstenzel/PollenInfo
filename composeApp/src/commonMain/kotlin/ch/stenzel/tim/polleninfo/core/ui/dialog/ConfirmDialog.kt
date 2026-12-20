package ch.stenzel.tim.polleninfo.core.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.platform.PlatformConfirmDialog

/** The colour of a [ConfirmDialog]'s icon badge. */
enum class DialogTone {
    /** Sage badge: a question without loss (discard edits, log out). */
    Neutral,

    /** Warm badge with a red icon: something is deleted for good. */
    Destructive,
}

/**
 * A confirmation question. Android: the Meadow dialog (Figma "Dialog") — a centred [icon] badge in
 * [tone], the serif [title], the centred [text], and the confirm button in [confirmStyle] above the
 * dismiss text button. iOS: the native alert — the confirm answer red when it deletes
 * ([DialogTone.Destructive]) or discards ([PillButtonStyle.Danger]), the dismiss answer as Cancel,
 * no icon.
 *
 * No text field belongs in it: on iOS, a field inside a Compose dialog gets a keyboard hidden behind
 * the dialog and scrambled input, so typing goes on a screen of its own (e.g. deleting the account).
 */
@Composable
fun ConfirmDialog(
    icon: ImageVector,
    tone: DialogTone,
    title: String,
    text: String,
    confirmLabel: String,
    confirmStyle: PillButtonStyle,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
) {
    PlatformConfirmDialog(icon, tone, title, text, confirmLabel, confirmStyle, onConfirm, dismissLabel, onDismiss)
}
