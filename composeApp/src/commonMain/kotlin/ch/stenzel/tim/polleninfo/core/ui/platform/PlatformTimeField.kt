package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.datetime.LocalTime

/**
 * A field showing [time] under [label] whose time is chosen with the platform's own picker, always
 * in 24-hour time. Android: the Meadow field that opens the Material dial in a Meadow dialog. iOS:
 * the Meadow frame and label around the native compact time pill, which opens the iOS wheel. Read
 * as "Report time, 08:00" rather than a bare time. [isError] marks the field red; when not
 * [enabled] no picker opens.
 */
@Composable
internal expect fun PlatformTimeField(
    label: String,
    time: LocalTime,
    enabled: Boolean,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
)
