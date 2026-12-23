package ch.stenzel.tim.polleninfo.core.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.PlatformImeOptions
import ch.stenzel.tim.polleninfo.core.ui.field.FieldStep

/**
 * The keyboard options that let a field's keyboard move through its form. iOS: the native bar above
 * the keyboard with "previous field" and "next field" — the only way on from the number pad, which
 * has no return key. Android: `null`, its keyboards all have the "next" key.
 */
@Composable
internal expect fun rememberFieldToolbarOptions(step: FieldStep): PlatformImeOptions?
