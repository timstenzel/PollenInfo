package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.then
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.stenzel.tim.polleninfo.core.ui.button.PillButton
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.error.ErrorContext
import ch.stenzel.tim.polleninfo.core.ui.error.message
import ch.stenzel.tim.polleninfo.core.ui.field.MeadowTextField
import ch.stenzel.tim.polleninfo.core.ui.field.fieldSteps
import ch.stenzel.tim.polleninfo.core.ui.layout.KeyBadge
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenFrame
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenHeader
import ch.stenzel.tim.polleninfo.core.ui.password.PasswordField
import ch.stenzel.tim.polleninfo.core.ui.status.Banner
import ch.stenzel.tim.polleninfo.feature.account.domain.model.MAX_PASSWORD_LENGTH
import ch.stenzel.tim.polleninfo.feature.account.domain.model.MIN_PASSWORD_LENGTH
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.RESET_CODE_LENGTH
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.RESET_CODE_VALIDITY_MINUTES
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetStep
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.account_email_label
import ch.stenzel.tim.polleninfo.resources.account_hide_confirmation
import ch.stenzel.tim.polleninfo.resources.account_hide_password
import ch.stenzel.tim.polleninfo.resources.account_password_hint
import ch.stenzel.tim.polleninfo.resources.account_password_too_long
import ch.stenzel.tim.polleninfo.resources.account_passwords_mismatch
import ch.stenzel.tim.polleninfo.resources.account_show_confirmation
import ch.stenzel.tim.polleninfo.resources.account_show_password
import ch.stenzel.tim.polleninfo.resources.reset_change_email
import ch.stenzel.tim.polleninfo.resources.reset_code_hint
import ch.stenzel.tim.polleninfo.resources.reset_code_label
import ch.stenzel.tim.polleninfo.resources.reset_code_sent
import ch.stenzel.tim.polleninfo.resources.reset_email_intro
import ch.stenzel.tim.polleninfo.resources.reset_new_confirmation_label
import ch.stenzel.tim.polleninfo.resources.reset_new_password_label
import ch.stenzel.tim.polleninfo.resources.reset_resend
import ch.stenzel.tim.polleninfo.resources.reset_resend_countdown
import ch.stenzel.tim.polleninfo.resources.reset_resend_wait_description
import ch.stenzel.tim.polleninfo.resources.reset_send_code
import ch.stenzel.tim.polleninfo.resources.reset_submit
import ch.stenzel.tim.polleninfo.resources.reset_title
import ch.stenzel.tim.polleninfo.resources.settings_section_account
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Resetting a forgotten password, opened from the log-in form's "Forgot password?" with the email
 * typed there. Not a tab, so the bottom bar is hidden; back leaves it ([onBack]).
 *
 * The email step asks for the address and sends the code; the code step then says — the same way
 * for every address — that a code was sent if an account exists, and for how long it is valid —
 * and takes the code with a new password typed twice. A successful reset leaves logged in ([onDone]).
 * Under "Reset password", "Send new code" (with its countdown) and "Change email" sit side by side,
 * or one under the other where they do not fit.
 */
@Composable
fun ResetPasswordScreen(
    initialEmail: String?,
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: ResetPasswordViewModel = koinViewModel(parameters = { parametersOf(initialEmail) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ResetPasswordEvent.Done -> onDone()
            }
        }
    }

    ScreenFrame(onBack = onBack) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            if (uiState.form.step == ResetStep.EMAIL) KeyBadge()
            ScreenHeader(
                overline = stringResource(Res.string.settings_section_account),
                title = stringResource(Res.string.reset_title),
            )
            when (uiState.form.step) {
                ResetStep.EMAIL -> EmailStep(uiState, viewModel)
                ResetStep.CODE -> CodeStep(uiState, viewModel)
            }
        }
    }
}

/** The intro, the address, then — once an attempt failed — its error, then "Send code". */
@Composable
private fun EmailStep(uiState: ResetPasswordUiState, viewModel: ResetPasswordViewModel) {
    Intro(stringResource(Res.string.reset_email_intro))
    Column(verticalArrangement = Arrangement.spacedBy(FIELD_GAP)) {
        MeadowTextField(
            state = viewModel.email,
            label = stringResource(Res.string.account_email_label),
            readOnly = uiState.isSending,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
            ),
            modifier = Modifier.semantics { contentType = ContentType.EmailAddress + ContentType.Username },
        )
        uiState.error?.let { ErrorBanner(it.message(ErrorContext.SEND_RESET_CODE)) }
    }
    Spacer(Modifier.height(24.dp))
    PillButton(
        onClick = viewModel::sendCode,
        style = PillButtonStyle.Primary,
        enabled = uiState.canSendCode,
        busy = uiState.isSending,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(Res.string.reset_send_code))
    }
}

/**
 * What happened, in the words used for every address — a code was sent if an account exists — then
 * the code, the new password twice, any error, and "Reset password".
 *
 * The address stays as a read-only user-name field above the code: iOS's password autofill saves a
 * new password only paired with the user name it sees on the screen.
 */
@Composable
private fun CodeStep(uiState: ResetPasswordUiState, viewModel: ResetPasswordViewModel) {
    val form = uiState.form
    val readOnly = uiState.isResetting
    val (codeStep, passwordStep, confirmationStep) = remember { fieldSteps(3) }
    Intro(
        stringResource(Res.string.reset_code_sent, uiState.sentTo.orEmpty(), RESET_CODE_VALIDITY_MINUTES),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
    Column(verticalArrangement = Arrangement.spacedBy(FIELD_GAP)) {
        MeadowTextField(
            state = viewModel.email,
            label = stringResource(Res.string.account_email_label),
            readOnly = true,
            modifier = Modifier.semantics { contentType = ContentType.EmailAddress + ContentType.Username },
        )
        MeadowTextField(
            state = viewModel.code,
            label = stringResource(Res.string.reset_code_label),
            readOnly = readOnly,
            // A neutral hint while it is incomplete: an error would flash at every digit typed.
            supportingText = if (form.code.isNotEmpty() && !form.isCodeComplete) {
                stringResource(Res.string.reset_code_hint, RESET_CODE_LENGTH)
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Next,
                autoCorrectEnabled = false,
            ),
            inputTransformation = CodeInput,
            step = codeStep,
            modifier = Modifier.semantics { contentType = ContentType.SmsOtpCode },
        )
        PasswordField(
            state = viewModel.password,
            label = Res.string.reset_new_password_label,
            visible = form.passwordVisible,
            onToggleVisible = viewModel::onPasswordVisibilityToggled,
            showLabel = Res.string.account_show_password,
            hideLabel = Res.string.account_hide_password,
            readOnly = readOnly,
            isError = form.passwordTooLong,
            supportingText = if (form.passwordTooLong) {
                stringResource(Res.string.account_password_too_long, MAX_PASSWORD_LENGTH)
            } else {
                stringResource(Res.string.account_password_hint, MIN_PASSWORD_LENGTH)
            },
            imeAction = ImeAction.Next,
            contentType = ContentType.NewPassword,
            step = passwordStep,
        )
        PasswordField(
            state = viewModel.confirmation,
            label = Res.string.reset_new_confirmation_label,
            visible = form.confirmationVisible,
            onToggleVisible = viewModel::onConfirmationVisibilityToggled,
            showLabel = Res.string.account_show_confirmation,
            hideLabel = Res.string.account_hide_confirmation,
            readOnly = readOnly,
            isError = form.passwordsMismatch,
            supportingText = if (form.passwordsMismatch) stringResource(Res.string.account_passwords_mismatch) else null,
            imeAction = ImeAction.Done,
            contentType = ContentType.NewPassword,
            step = confirmationStep,
        )
        uiState.error?.let { error ->
            val context = when (uiState.failedRequest) {
                ResetRequest.SEND_CODE -> ErrorContext.SEND_RESET_CODE
                ResetRequest.RESET -> ErrorContext.RESET_PASSWORD
            }
            ErrorBanner(error.message(context))
        }
    }
    Spacer(Modifier.height(24.dp))
    PillButton(
        onClick = viewModel::reset,
        style = PillButtonStyle.Primary,
        enabled = uiState.canReset,
        busy = uiState.isResetting,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(Res.string.reset_submit))
    }
    Spacer(Modifier.height(8.dp))
    // Side by side when both fit; otherwise "Change email" moves to its own line rather than
    // breaking either label (French, large fonts).
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        ResendButton(uiState, onClick = viewModel::resendCode)
        PillButton(
            onClick = viewModel::changeEmail,
            style = PillButtonStyle.Text,
            enabled = uiState.canChangeEmail,
        ) {
            Text(stringResource(Res.string.reset_change_email))
        }
    }
}

/**
 * "Send new code", disabled with the remaining time while the countdown runs. The label a screen
 * reader reads says the seconds in words; the visible "(0:42)" alone would be read as a time.
 */
@Composable
private fun ResendButton(uiState: ResetPasswordUiState, onClick: () -> Unit) {
    val seconds = uiState.resendSeconds
    val waitDescription = if (seconds > 0) {
        pluralStringResource(Res.plurals.reset_resend_wait_description, seconds, seconds)
    } else {
        null
    }
    PillButton(
        onClick = onClick,
        style = PillButtonStyle.Text,
        enabled = uiState.canResend,
        busy = uiState.isSending,
        modifier = Modifier.semantics { waitDescription?.let { contentDescription = it } },
    ) {
        Text(
            if (seconds > 0) {
                stringResource(Res.string.reset_resend_countdown, countdownText(seconds))
            } else {
                stringResource(Res.string.reset_resend)
            },
        )
    }
}

/** Minutes and seconds, as "1:00" or "0:42". */
private fun countdownText(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** A failed request, said once when it appears, as on the Account screen. */
@Composable
private fun ErrorBanner(text: String) {
    Banner(
        text = text,
        icon = Icons.Default.ErrorOutline,
        iconTint = MaterialTheme.colorScheme.error,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    )
}

/** Digits only, at most [RESET_CODE_LENGTH]: anything else typed or pasted is refused as a whole. */
private val CodeInput = InputTransformation.maxLengthReject(RESET_CODE_LENGTH).then {
    if (asCharSequence().any { it !in '0'..'9' }) revertAllChanges()
}

@Composable
private fun Intro(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 20.dp),
    )
}

/** Between the form's fields and banners, as on the Account screen. */
private val FIELD_GAP = 14.dp
