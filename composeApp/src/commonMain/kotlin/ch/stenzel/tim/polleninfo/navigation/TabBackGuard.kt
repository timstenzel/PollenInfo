package ch.stenzel.tim.polleninfo.navigation

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Whether the system back leaves a tab screen other than Home. Android: yes — Android's back from a
 * tab lands on Home ([navigateToTab] keeps Home under every tab), and from Home leaves the app. iOS:
 * no — the system back there is the swipe from the left screen edge, and an iPhone app's tabs are
 * never left by it; only a pushed screen (one with a back button) is.
 */
internal expect val systemBackLeavesTab: Boolean

/**
 * Swallows the system back on a tab screen where [systemBackLeavesTab] is `false` (iOS), and does
 * nothing on Android. Composed in the tab's destination, so it is registered after the `NavHost`'s
 * own back handler and is asked first (the last registered enabled handler takes the event). A
 * swipe already going back from a pushed screen stays with the handler that started it, even when
 * the tab below is composed for the transition.
 */
@Composable
internal fun TabBackGuard() {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = !systemBackLeavesTab,
        onBackCompleted = {},
    )
}
