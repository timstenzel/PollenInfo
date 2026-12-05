package ch.stenzel.tim.polleninfo.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import ch.stenzel.tim.polleninfo.core.ui.button.PillButton
import ch.stenzel.tim.polleninfo.core.ui.button.PillButtonStyle
import ch.stenzel.tim.polleninfo.core.ui.error.ErrorContext
import ch.stenzel.tim.polleninfo.core.ui.error.message
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenFrame
import ch.stenzel.tim.polleninfo.core.ui.layout.ScreenHeader
import ch.stenzel.tim.polleninfo.core.ui.password.PasswordField
import ch.stenzel.tim.polleninfo.core.ui.status.Banner
import ch.stenzel.tim.polleninfo.resources.Res
import ch.stenzel.tim.polleninfo.resources.account_hide_password
import ch.stenzel.tim.polleninfo.resources.account_password_label
import ch.stenzel.tim.polleninfo.resources.account_show_password
import ch.stenzel.tim.polleninfo.resources.settings_account_delete
import ch.stenzel.tim.polleninfo.resources.settings_account_delete_text
import ch.stenzel.tim.polleninfo.resources.settings_section_account
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Deleting the account, opened from Settings: the warning that the account and every answer go for
 * good, the password asked again, and the red "Delete account" button with a progress indicator
 * while it runs. A failure shows as a `Banner` under the field. Not a tab, so the bottom bar is
 * hidden; [onDone] closes the screen — after the deletion, or from the back button (ignored while
 * deleting); the back gesture leaves without deleting as well.
 */
@Composable
fun DeleteAccountScreen(
    onDone: () -> Unit,
    viewModel: DeleteAccountViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                DeleteAccountEvent.Done -> onDone()
            }
        }
    }

    // While the deletion runs, the system back (Android back, iOS swipe) is swallowed like the
    // screen's own back button; otherwise it pops the screen as usual.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.isDeleting,
        onBackCompleted = {},
    )
    ScreenFrame(onBack = { if (!uiState.isDeleting) onDone() }) { contentPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // The overline is the place this screen belongs to: Settings' account section.
            ScreenHeader(
                overline = stringResource(Res.string.settings_section_account),
                title = stringResource(Res.string.settings_account_delete),
            )
            Text(
                text = stringResource(Res.string.settings_account_delete_text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            PasswordField(
                value = uiState.password,
                onValueChange = viewModel::onPasswordChanged,
                label = Res.string.account_password_label,
                visible = uiState.passwordVisible,
                onToggleVisible = viewModel::onPasswordVisibilityToggled,
                showLabel = Res.string.account_show_password,
                hideLabel = Res.string.account_hide_password,
                enabled = !uiState.isDeleting,
                isError = uiState.error != null,
            )
            uiState.error?.let { error ->
                Banner(
                    text = error.message(ErrorContext.DELETE_ACCOUNT),
                    icon = Icons.Default.ErrorOutline,
                    iconTint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
            }
            Spacer(Modifier.height(4.dp))
            PillButton(
                onClick = viewModel::onDeleteConfirmed,
                style = PillButtonStyle.Danger,
                enabled = uiState.canDelete,
                busy = uiState.isDeleting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.settings_account_delete))
            }
        }
    }
}
