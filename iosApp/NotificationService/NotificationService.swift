import ComposeApp
import Foundation
import UserNotifications

/// Words an alarm push on the phone before iOS shows it, in the app language, with the same shared
/// code and texts as Android (`wordPushNotification`, which reads the language and the app's
/// snapshot of its texts from the App Group). The backend sends what happened, not text:
/// the push carries the data keys and, as its alert, only the names of the fallback texts in the
/// app's `Localizable.xcstrings`. If the wording fails or does not finish in time, the push is shown
/// as it came — "PollenInfo" / "New pollen notification" in the phone's language — so no alarm is
/// lost. Everything else of the push (its grouping key, sound) is kept.
final class NotificationService: UNNotificationServiceExtension, @unchecked Sendable {
    /// Guards the two fields below: the wording's completion and the system's timeout race to
    /// deliver, and only the first may.
    private let lock = NSLock()
    private var contentHandler: ((UNNotificationContent) -> Void)?
    private var original: UNNotificationContent?

    override func didReceive(
        _ request: UNNotificationRequest,
        withContentHandler contentHandler: @escaping (UNNotificationContent) -> Void
    ) {
        lock.withLock {
            self.contentHandler = contentHandler
            self.original = request.content
        }
        NotificationServiceEntryKt.wordPushNotification(
            userInfo: request.content.userInfo,
            appGroup: Bundle.main.object(forInfoDictionaryKey: "APP_GROUP") as? String
        ) { title, body in
            // Held strongly: iOS keeps the extension alive until it delivers, and so does this.
            self.deliver(title: title, body: body)
        }
    }

    override func serviceExtensionTimeWillExpire() {
        deliver(title: nil, body: nil)
    }

    /// Hands iOS the push with [title] and [body], or as it came if either is `nil`; only the first
    /// call does anything.
    private func deliver(title: String?, body: String?) {
        let (handler, original) = lock.withLock {
            let pending = (self.contentHandler, self.original)
            self.contentHandler = nil
            return pending
        }
        guard let handler, let original else { return }
        guard let title, let body,
              let worded = original.mutableCopy() as? UNMutableNotificationContent
        else {
            handler(original)
            return
        }
        worded.title = title
        worded.body = body
        handler(worded)
    }
}
