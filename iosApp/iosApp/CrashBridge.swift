import ComposeApp
import FirebaseCrashlytics

/// Crashlytics' collection switch for the shared code (`IosCrashBridge`), which applies the user's
/// choice from Settings (on by default) at start and after every change. Crashlytics persists it,
/// so a crash early in the next launch still honours it.
///
/// While collection is off, Crashlytics still writes a crash to disk and would send it once
/// collection is switched on again; such reports are deleted instead, so a crash that happened while
/// the user had opted out is never sent.
///
/// A Debug build never reports: its Info.plist turns collection off
/// (`FirebaseCrashlyticsCollectionEnabled`), and since a runtime call overrides that value, this
/// bridge then keeps collection off whatever it is given.
final class CrashBridge: NSObject, IosCrashBridge {
    func setCollectionEnabled(enabled: Bool) {
        #if DEBUG
        let allowed = false
        #else
        let allowed = enabled
        #endif
        let crashlytics = Crashlytics.crashlytics()
        crashlytics.setCrashlyticsCollectionEnabled(allowed)
        if !allowed {
            crashlytics.deleteUnsentReports()
        }
    }
}
