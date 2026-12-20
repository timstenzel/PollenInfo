package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.uikit.LocalUIViewController
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.dialog.DialogTone

/**
 * The native iOS alert of a confirmation question, built from [confirmAlertSpec]: the confirm
 * answer red when it deletes or discards, the dismiss answer as Cancel. [icon] has no place in it.
 * Presented when it enters composition, dismissed if it leaves while still shown.
 */
@Composable
internal actual fun PlatformConfirmDialog(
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
    val spec = confirmAlertSpec(tone, confirmStyle, title, text, confirmLabel, dismissLabel)
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    NativeAlert(spec) { index ->
        when (index) {
            CONFIRM_ACTION_INDEX -> currentOnConfirm()
            else -> currentOnDismiss()
        }
    }
}

/**
 * Presents [spec] as a native alert from the top-most screen while in composition, tinted with the
 * Meadow primary colour. [onAction] gets the index of the tapped answer, once; leaving composition
 * dismisses an alert not yet answered.
 */
@Composable
internal fun NativeAlert(spec: AlertSpec, onAction: (Int) -> Unit) {
    val host = LocalUIViewController.current
    val tint = MaterialTheme.colorScheme.primary.toUIColor()
    val currentOnAction by rememberUpdatedState(onAction)
    DisposableEffect(spec, host) {
        val presented = presentAlert(host, spec, tint) { index -> currentOnAction(index) }
        onDispose { presented.dismissIfShown() }
    }
}
