import Foundation

/// The extension links the shared `ComposeApp` framework but not Firebase. CrashKiOS's Crashlytics
/// interop in that framework forces a reference to this one Crashlytics function, even though the
/// extension never starts crash reporting (only the app's `MainViewController` does). This empty
/// definition satisfies the linker; it is never called. The app links the real one from the
/// Crashlytics package.
@_cdecl("FIRCLSExceptionRecordNSException")
func crashlyticsRecordExceptionUnused(_ exception: NSException) {}
