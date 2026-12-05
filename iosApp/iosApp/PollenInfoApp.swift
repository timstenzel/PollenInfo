import ComposeApp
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
            ComposeHost()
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

/// Registers with APNs at every launch, so the phone can receive alarm pushes once notifications are
/// allowed (iOS keeps the registration across launches; asking again is cheap and picks up a changed
/// device token). The notification prompt itself is the shared code's (Alarms tab).
final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        application.registerForRemoteNotifications()
        return true
    }
}

private struct ComposeHost: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(apiBaseUrl: apiBaseUrl())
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
