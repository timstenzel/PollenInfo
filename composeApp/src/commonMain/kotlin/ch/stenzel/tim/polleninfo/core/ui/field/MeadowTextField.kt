package ch.stenzel.tim.polleninfo.core.ui.field

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ch.stenzel.tim.polleninfo.core.ui.platform.rememberFieldToolbarOptions

/**
 * The Meadow text field (Figma "TextField"): [label] small above the typed text on the raised colour
 * with a hairline edge — the same box as [SelectField] — that turns `primary` and 2 dp while focused
 * and red with [isError]. [supportingText] (a hint or the error) sits below the box, red with
 * [isError]; [trailingIcon] (e.g. the password eye) at the end of the box.
 *
 * The text lives in [state], owned by the screen's ViewModel. [readOnly] keeps it as it is (e.g. while
 * a form is being sent); it looks like [enabled] `false`. With an [obfuscation] mode the field is a
 * `BasicSecureTextField`, the recommended password field: its text is hidden or shown as the mode
 * says, and it cannot be copied.
 *
 * Known and accepted (maintainer, 2026-12-06): on iOS (Compose 1.12 and 1.13) the secure field hands
 * its plain text to the accessibility tree even while hidden, so VoiceOver can read a hidden password
 * aloud. The old `PasswordVisualTransformation` handed over dots.
 *
 * [inputTransformation] limits what can be typed (e.g. digits only); the plain field only.
 *
 * [step], the field's place in a form of several, adds the iPhone's previous/next buttons above the
 * keyboard; the keyboard's own "next" key is still [keyboardOptions]' `imeAction`.
 *
 * The label and the supporting text belong to the field's own focus stop, so a screen reader reads
 * them with it; an error is also reported as the field's error state, said once.
 */
@Composable
fun MeadowTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    supportingText: String? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    obfuscation: TextObfuscationMode? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    inputTransformation: InputTransformation? = null,
    step: FieldStep? = null,
) {
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val accent = when {
        isError -> colors.error
        focused -> colors.primary
        else -> null
    }
    val dimmed = !enabled || readOnly
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface)
    val cursorBrush = SolidColor(if (isError) colors.error else colors.primary)
    val fieldKeyboardOptions = if (step == null) {
        keyboardOptions
    } else {
        keyboardOptions.copy(platformImeOptions = rememberFieldToolbarOptions(step))
    }
    val fieldModifier = modifier
        .fillMaxWidth()
        .then(if (step != null) Modifier.focusRequester(step.own) else Modifier)
        .semantics { if (isError && supportingText != null) error(supportingText) }
    val decorator = TextFieldDecorator { innerTextField ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HEIGHT)
                    .background(colors.surfaceContainerLowest, MaterialTheme.shapes.medium)
                    .border(
                        width = if (accent != null) 2.dp else 1.dp,
                        color = accent ?: colors.outlineVariant,
                        shape = MaterialTheme.shapes.medium,
                    )
                    .padding(start = 16.dp, end = if (trailingIcon != null) 2.dp else 14.dp)
                    .alpha(if (dimmed) DISABLED_ALPHA else 1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = accent ?: colors.onSurfaceVariant)
                    innerTextField()
                }
                trailingIcon?.invoke()
            }
            supportingText?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isError) colors.error else colors.onSurfaceVariant,
                    // An error is already said as the field's error state; a hint is read as text.
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .then(if (isError) Modifier.clearAndSetSemantics {} else Modifier),
                )
            }
        }
    }
    if (obfuscation == null) {
        BasicTextField(
            state = state,
            enabled = enabled,
            readOnly = readOnly,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = fieldKeyboardOptions,
            inputTransformation = inputTransformation,
            interactionSource = interactionSource,
            decorator = decorator,
            modifier = fieldModifier,
        )
    } else {
        BasicSecureTextField(
            state = state,
            enabled = enabled,
            readOnly = readOnly,
            textObfuscationMode = obfuscation,
            textStyle = textStyle,
            cursorBrush = cursorBrush,
            keyboardOptions = fieldKeyboardOptions,
            interactionSource = interactionSource,
            decorator = decorator,
            modifier = fieldModifier,
        )
    }
}

private val HEIGHT = 64.dp
private const val DISABLED_ALPHA = 0.38f
