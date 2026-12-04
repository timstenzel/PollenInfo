package ch.stenzel.tim.polleninfo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.window.ComposeUIViewController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.stenzel.tim.polleninfo.core.di.appModules
import ch.stenzel.tim.polleninfo.core.language.AppLanguage
import ch.stenzel.tim.polleninfo.core.language.IosLanguageRepository
import org.koin.compose.koinInject
import org.koin.core.context.startKoin

/**
 * The iOS entry point, hosted by the SwiftUI app in `iosApp/`. [apiBaseUrl] (no trailing slash)
 * comes from the app's `Info.plist`, which takes it from the build configuration (`iosApp/Config/`):
 * the local backend in Debug, production in Release. Checked on the Simulator and the iPhone
 * (`iosApp/CHECKLIST.md`).
 */
fun MainViewController(apiBaseUrl: String) = ComposeUIViewController(
    configure = {
        startKoin { modules(appModules(apiBaseUrl)) }
    },
) { LanguageRoot { App() } }

/**
 * Recomposes [content] whole when the app language changes, so every screen is in the new language
 * at once (Android re-creates the activity instead). A **static** local: a new value makes every
 * composable below it recompose, skipping none, while remembered state and navigation stay — and
 * each string resource then reads the new language.
 */
@Composable
private fun LanguageRoot(content: @Composable () -> Unit) {
    val repository = koinInject<IosLanguageRepository>()
    val language by repository.language.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalAppLanguage provides language, content = content)
}

private val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.SYSTEM }
