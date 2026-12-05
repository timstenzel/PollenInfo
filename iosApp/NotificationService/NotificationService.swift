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
///
/// The badge counts the notifications since the app was last opened: the PollenInfo notifications
/// still in Notification Center plus this one (the app resets it to zero when it becomes active and
/// leaves the notifications in place). If the count is not known in time, the push's own badge stays.
final class NotificationService: UNNotificationServiceExtension, @unchecked Sendable {
    /// Guards the two fields below: the wording's completion and the system's timeout race to
    /// deliver, and only the first may.
    private let lock = NSLock()
    private var contentHandler: ((UNNotificationContent) -> Void)?
    private var original: UNNotificationContent?
    private var badge: Int?

    override func didReceive(
        _ request: UNNotificationRequest,
        withContentHandler contentHandler: @escaping (UNNotificationContent) -> Void
    ) {
        lock.withLock {
            self.contentHandler = contentHandler
            self.original = request.content
        }
        // Every notification of this app is a pollen notification: the app posts none of its own.
        UNUserNotificationCenter.current().getDeliveredNotifications { delivered in
            self.lock.withLock { self.badge = delivered.count + 1 }
            self.word()
        }
    }

    /// Words the push received last, unless it has already been delivered (timeout).
    private func word() {
        guard let userInfo = lock.withLock({ self.original?.userInfo }) else { return }
        NotificationServiceEntryKt.wordPushNotification(
            userInfo: userInfo,
            appGroup: Bundle.main.object(forInfoDictionaryKey: "APP_GROUP") as? String
        ) { title, body in
            // Held strongly: iOS keeps the extension alive until it delivers, and so does this.
            self.deliver(title: title, body: body)
        }
    }

    override func serviceExtensionTimeWillExpire() {
        deliver(title: nil, body: nil)
    }

    /// Hands iOS the push with [title] and [body], or with the text as it came if either is `nil`,
    /// and with the counted badge once known; only the first call does anything.
    private func deliver(title: String?, body: String?) {
        let (handler, original, badge) = lock.withLock {
            let pending = (self.contentHandler, self.original, self.badge)
            self.contentHandler = nil
            return pending
        }
        guard let handler, let original else { return }
        guard let content = original.mutableCopy() as? UNMutableNotificationContent else {
            handler(original)
            return
        }
        if let title, let body {
            content.title = title
            content.body = body
        }
        if let badge {
            content.badge = NSNumber(value: badge)
        }
        handler(content)
    }
}
