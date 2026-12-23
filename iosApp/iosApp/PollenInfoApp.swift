import ComposeApp
import FirebaseCore
import FirebaseMessaging
import SwiftUI
import UserNotifications

/// Hosts the shared Compose app full-screen. Compose pads itself for the safe areas and the
/// keyboard, so the host ignores them. The host's background is the launch screen's colour
/// (`LaunchBackground` in the asset catalog), so nothing else shows before Compose draws.
///
/// Whenever the app becomes active, the badge goes back to zero — it counts the notifications that
/// arrived since the app was last opened (`NotificationService`) — while the notifications stay in
/// Notification Center.
@main
struct PollenInfoApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            ComposeHost(
                pushBridge: appDelegate.pushBridge,
                crashBridge: appDelegate.crashBridge,
                credentialBridge: appDelegate.credentialBridge
            )
                // The launch screen's colour, behind Compose until its first frame is drawn.
                .background(Color("LaunchBackground"))
                .ignoresSafeArea()
        }
        .onChange(of: scenePhase, initial: true) { _, phase in
            if phase == .active {
                UNUserNotificationCenter.current().setBadgeCount(0)
            }
        }
    }
}

/// Starts Firebase (this configuration's `GoogleService-Info.plist`, copied in by the build phase
/// "Copy Firebase Config"), which also starts Crashlytics (fatal crashes of Release builds, switched
/// by the shared code through [crashBridge]), and registers with APNs at every launch, so the phone can receive alarm
/// pushes once notifications are allowed (iOS keeps the registration across launches; asking again
/// is cheap and picks up a changed device token). The APNs token goes to Firebase through
/// [pushBridge], which gives the shared code the push address. The notification prompt itself is
/// the shared code's (Alarms tab).
///
/// A notification arriving while the app is open shows as a banner with sound, like one arriving
/// while it is closed. Tapping one opens the app (no deep link).
final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    let pushBridge = PushBridge()
    let crashBridge = CrashBridge()
    let credentialBridge = CredentialBridge()

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        FirebaseApp.configure()
        Messaging.messaging().delegate = pushBridge
        UNUserNotificationCenter.current().delegate = self
        application.registerForRemoteNotifications()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        pushBridge.apnsTokenReceived(deviceToken)
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        pushBridge.apnsRegistrationFailed(error)
    }

    nonisolated func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification
    ) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }
}

private struct ComposeHost: UIViewControllerRepresentable {
    let pushBridge: PushBridge
    let crashBridge: CrashBridge
    let credentialBridge: CredentialBridge

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(
            apiBaseUrl: apiBaseUrl(),
            pushBridge: pushBridge,
            crashBridge: crashBridge,
            credentialBridge: credentialBridge
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}

    /// The backend address of this build configuration, from Info.plist (`API_BASE_URL`).
    private func apiBaseUrl() -> String {
        guard let url = Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String,
              !url.isEmpty
        else {
            fatalError("API_BASE_URL missing from Info.plist")
        }
        return url
    }
}
