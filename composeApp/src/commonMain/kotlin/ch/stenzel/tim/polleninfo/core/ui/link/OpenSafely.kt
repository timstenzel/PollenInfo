package ch.stenzel.tim.polleninfo.core.ui.link

import androidx.compose.ui.platform.UriHandler

/**
 * Opens [uri] in the browser or mail app. A device with no mail app or browser has nothing to open
 * the link with; the tap then does nothing rather than crash the screen.
 */
fun UriHandler.openSafely(uri: String) {
    try {
        openUri(uri)
    } catch (_: Exception) {
    }
}
