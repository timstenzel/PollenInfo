import ComposeApp
import SwiftUI

/// Hosts the shared Compose app full-screen. Compose pads itself for the safe areas and the
/// keyboard, so the host ignores them. The host's background is the launch screen's colour
/// (`LaunchBackground` in the asset catalog), so nothing else shows before Compose draws.
@main
struct PollenInfoApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ComposeHost()
                // The launch screen's colour, behind Compose until its first frame is drawn.
                .background(Color("LaunchBackground"))
                .ignoresSafeArea()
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
