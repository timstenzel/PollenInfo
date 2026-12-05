import ComposeApp
import FirebaseInstallations
import FirebaseMessaging
import Foundation
import UIKit

/// The push address for the shared code (`IosPushBridge`): this install's Firebase Installation ID,
/// registered with FCM (`FirebaseMessagingInstallationIdEnabled` in Info.plist), as on Android.
///
/// FCM needs the APNs device token first, which the app delegate hands over
/// (`FirebaseAppDelegateProxyEnabled` is off, so nothing is swizzled). A request made before the
/// token has arrived waits for it; if APNs registration fails, waiting requests fail with its reason
/// and the next request asks APNs again. Firebase reports the address at every launch and after a
/// change (`messaging(_:didReceiveRegistration:)`); the shared code sends it to the backend.
final class PushBridge: NSObject, IosPushBridge, MessagingDelegate, @unchecked Sendable {
    /// Guards every field below: Firebase and APNs answer on threads of their choosing.
    private let lock = NSLock()
    private var hasApnsToken = false
    private var waiting: [AddressCompletion] = []
    private var listener: ((String) -> Void)?
    private var latestAddress: String?

    // MARK: From the app delegate

    func apnsTokenReceived(_ token: Data) {
        Messaging.messaging().apnsToken = token
        let pending = lock.withLock {
            hasApnsToken = true
            defer { waiting = [] }
            return waiting
        }
        pending.forEach(register)
    }

    func apnsRegistrationFailed(_ error: Error) {
        let pending = lock.withLock {
            defer { waiting = [] }
            return waiting
        }
        pending.forEach { $0.answer(nil, error.localizedDescription) }
    }

    // MARK: IosPushBridge

    func requestAddress(completion: @escaping (String?, String?) -> Void) {
        let completion = AddressCompletion(answer: completion)
        let ready = lock.withLock {
            if !hasApnsToken { waiting.append(completion) }
            return hasApnsToken
        }
        if ready {
            register(completion)
        } else {
            // Asks APNs again, in case the registration at launch failed.
            DispatchQueue.main.async { UIApplication.shared.registerForRemoteNotifications() }
        }
    }

    func setOnAddressChanged(listener: @escaping (String) -> Void) {
        let latest = lock.withLock {
            self.listener = listener
            return latestAddress
        }
        if let latest { listener(latest) }
    }

    // MARK: MessagingDelegate

    func messaging(_ messaging: Messaging, didReceiveRegistration installationId: String?) {
        guard let installationId else { return }
        let listener = lock.withLock {
            latestAddress = installationId
            return self.listener
        }
        listener?(installationId)
    }

    // MARK: Private

    /// Registers with FCM (again, harmlessly, if already registered) and answers with the FID.
    private func register(_ completion: AddressCompletion) {
        Messaging.messaging().register { error in
            if let error {
                completion.answer(nil, error.localizedDescription)
                return
            }
            Installations.installations().installationID { address, error in
                completion.answer(address, address == nil ? (error?.localizedDescription ?? "no installation ID") : nil)
            }
        }
    }
}

/// The shared code's completion, which may be called once from any thread (`IosPushBridge`), so it
/// may cross into Firebase's callbacks.
private struct AddressCompletion: @unchecked Sendable {
    let answer: (String?, String?) -> Void
}
