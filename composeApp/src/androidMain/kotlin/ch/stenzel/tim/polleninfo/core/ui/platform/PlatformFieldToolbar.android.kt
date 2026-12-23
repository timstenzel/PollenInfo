package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.PlatformImeOptions
import ch.stenzel.tim.polleninfo.core.ui.field.FieldStep

@Composable
internal actual fun rememberFieldToolbarOptions(step: FieldStep): PlatformImeOptions? = null
