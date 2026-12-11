package ch.stenzel.tim.polleninfo.feature.passwordreset.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.LiveRegionMode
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
import ch.stenzel.tim.polleninfo.core.ui.layout.KeyBadge
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenFrame
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenHeader
import ch.stenzel.tim.polleninfo.core.ui.status.Banner
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.RESET_CODE_VALIDITY_MINUTES
import ch.stenzel.tim.polleninfo.feature.passwordreset.domain.model.ResetStep
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.account_email_label
import ch.stenzel.tim.polleninfo.resources.reset_code_sent
import ch.stenzel.tim.polleninfo.resources.reset_email_intro
import ch.stenzel.tim.polleninfo.resources.reset_send_code
import ch.stenzel.tim.polleninfo.resources.reset_title
import ch.stenzel.tim.polleninfo.resources.settings_section_account
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Resetting a forgotten password, opened from the log-in form's "Forgot password?" with the email
 * typed there. Not a tab, so the bottom bar is hidden; back leaves it ([onBack]).
 *
 * The email step asks for the address and sends the code; the code step then says — the same way
 * for every address — that a code was sent if an account exists, and for how long it is valid.
 */
@Composable
fun ResetPasswordScreen(
    initialEmail: String?,
    onBack: () -> Unit,
    viewModel: ResetPasswordViewModel = koinViewModel(parameters = { parametersOf(initialEmail) }),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
                ResetStep.CODE -> CodeStep(uiState)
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
        uiState.error?.let { error ->
            Banner(
                text = error.message(ErrorContext.SEND_RESET_CODE),
                icon = Icons.Default.ErrorOutline,
                iconTint = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            )
        }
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

/** What happened, in the words used for every address: a code was sent if an account exists. */
@Composable
private fun CodeStep(uiState: ResetPasswordUiState) {
    Intro(
        stringResource(Res.string.reset_code_sent, uiState.sentTo.orEmpty(), RESET_CODE_VALIDITY_MINUTES),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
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
