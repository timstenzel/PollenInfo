package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.ui.button.PillButton
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.field.SelectField
import ch.stenzel.tim.polleninfo.core.ui.format.formatTime
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.alarm_time_description
import ch.stenzel.tim.polleninfo.resources.alarm_time_picker_confirm
import ch.stenzel.tim.polleninfo.resources.common_cancel
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * A field showing [time] (Figma "TextField" with a clock) that opens the Meadow time picker: [label]
 * as its overline, large hour and minute boxes, the 24-hour dial, Cancel and OK.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal actual fun PlatformTimeField(
    label: String,
    time: LocalTime,
    enabled: Boolean,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier,
    isError: Boolean,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val description = stringResource(Res.string.alarm_time_description, label, formatTime(time))
    SelectField(
        label = label,
        value = formatTime(time),
        trailingIcon = Icons.Default.Schedule,
        isError = isError,
        enabled = enabled,
        onClick = { showPicker = true },
        modifier = modifier.semantics { contentDescription = description },
    )

    if (showPicker) {
        val pickerState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true,
        )
        val colors = MaterialTheme.colorScheme
        BasicAlertDialog(onDismissRequest = { showPicker = false }) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerLowest) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(20.dp))
                    TimePicker(
                        state = pickerState,
                        colors = TimePickerDefaults.colors(
                            clockDialColor = colors.surfaceContainerHighest,
                            clockDialSelectedContentColor = colors.onPrimary,
                            clockDialContentColor = colors.onSurface,
                            selectorColor = colors.primary,
                            containerColor = colors.surfaceContainerLowest,
                            timeSelectorSelectedContainerColor = colors.primaryContainer,
                            timeSelectorContainerColor = colors.surfaceContainerHighest,
                            timeSelectorSelectedContentColor = colors.onPrimaryContainer,
                            timeSelectorContentColor = colors.onSurface,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                        PillButton(onClick = { showPicker = false }, style = PillButtonStyle.Text) {
                            Text(stringResource(Res.string.common_cancel))
                        }
                        PillButton(
                            onClick = {
                                onTimeSelected(LocalTime(pickerState.hour, pickerState.minute))
                                showPicker = false
                            },
                            style = PillButtonStyle.Text,
                        ) { Text(stringResource(Res.string.alarm_time_picker_confirm)) }
                    }
                }
            }
        }
    }
}
