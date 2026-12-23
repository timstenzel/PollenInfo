import AuthenticationServices
import ComposeApp
import OSLog
import Security
import UIKit

/// Asks iOS to save a login for the shared code (`IosCredentialBridge`): the system's own dialog, for
/// the website polleninfo.ch, in the password manager the user has chosen.
///
/// iOS accepts this only for a domain in the app's Associated Domains (`ASSOCIATED_DOMAIN` in the
/// xcconfig) whose association file names the app; otherwise it shows nothing and reports an error.
/// Every outcome counts as answered: saving is only an offer. A failure is logged by its domain and
/// code, never with the email or password.
final class CredentialBridge: NSObject, IosCredentialBridge {
    private static let host = "polleninfo.ch"
    private static let logger = Logger(subsystem: "ch.stenzel.tim.polleninfo", category: "CredentialBridge")

    func save(email: String, password: String, onAnswered: @escaping () -> Void) {
        let answer = Answer(call: onAnswered)
        if #available(iOS 26.2, *) {
            Task { @MainActor in
                await Self.save(email: email, password: password)
                answer.call()
            }
        } else {
            SecAddSharedWebCredential(Self.host as CFString, email as CFString, password as CFString) { error in
                if let error { Self.noteFailure(error as Error) }
                answer.call()
            }
        }
    }

    @available(iOS 26.2, *)
    @MainActor
    private static func save(email: String, password: String) async {
        guard let window = keyWindow() else { return }
        do {
            try await ASCredentialDataManager().save(
                password: ASPasswordCredential(user: email, password: password),
                for: ASAutoFillURLScope(scheme: .https, host: host),
                anchor: window
            )
        } catch {
            noteFailure(error)
        }
    }

    @MainActor
    private static func keyWindow() -> UIWindow? {
        UIApplication.shared.connectedScenes
            .compactMap { ($0 as? UIWindowScene)?.keyWindow }
            .first
    }

    private static func noteFailure(_ error: Error) {
        let error = error as NSError
        logger.info("The login was not saved: \(error.domain, privacy: .public) \(error.code, privacy: .public)")
    }
}

/// The shared code's completion, which may be called once from any thread (`IosCredentialBridge`), so
/// it may cross into the system's callbacks.
private struct Answer: @unchecked Sendable {
    let call: () -> Void
}
