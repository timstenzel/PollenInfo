package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.dialog.DialogTone

/**
 * A confirmation question in the platform's own form. Android: the Meadow dialog with its [icon]
 * badge and the confirm button in [confirmStyle]. iOS: the native alert built from
 * [confirmAlertSpec] — confirm in red when it deletes or discards, dismiss as Cancel; [icon] has no
 * place in it. Each answer calls its callback once.
 */
@Composable
internal expect fun PlatformConfirmDialog(
    icon: ImageVector,
    tone: DialogTone,
    title: String,
    text: String,
    confirmLabel: String,
    confirmStyle: PillButtonStyle,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
)
