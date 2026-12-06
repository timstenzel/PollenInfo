# Tasks: ios-push-and-crash

Requirements: `requirements.md` in this folder. Prerequisites done **by the maintainer, by hand**
are named at the start of the task that needs them. The implementer first writes the step-by-step
guide for them into the operations runbook, then stops and asks the maintainer to carry them out
before verifying anything that depends on them. Steps that need the maintainer's own accounts
(developer portal, Firebase console, crash console) are confirmed by the maintainer.

Simulator checks that rely on entitlements (App Group, push) use a **signed** build (the
maintainer's team, or "Sign to Run Locally"); `CODE_SIGNING_ALLOWED=NO` builds drop entitlements and
serve only as the build gate.

## Task [01-notification-wording-on-iphone]

A visible alert push reaching the iPhone app is reworded on the phone, before it is shown, into the
same title and body Android produces for the same data — in the language chosen in the app, or the
phone's language for "System default". If the wording cannot run in time, a short generic fallback
text in the phone's language is shown instead. This task builds the notification extension, the
language-explicit wording in shared code, the language sharing between app and extension, and the
signing they need, and proves on a real iPhone that the shared framework fits the extension's memory
limit (annex decision A). If it does not fit, stop: the maintainer decides on fallback B (a small
separate shared module, which then also needs `checkTranslations` and the full Gradle gates) before
task 02 starts.

Pushes in this task are sent by hand — `xcrun simctl push` on the Simulator, Apple's push console
(direct APNs with the device token) on the iPhone. No server or Firebase change yet.

**Maintainer prerequisite:** explicit App IDs for app and extension (Debug and Release) with Push
Notifications and App Groups; App Groups `group.ch.stenzel.tim.polleninfo` and `.debug`; an APNs
auth key (used here through Apple's push console, uploaded to Firebase in task 02).

### Implementation steps

- [x] Write the developer-portal guide (App IDs, extension ids, capabilities, App Groups, APNs key) in the operations runbook; update the local-settings example, the README's getting-started and checklist row 5 for "paid team only, no Personal Team"; ask the maintainer to carry out the portal steps
- [x] Confirm first that a `simctl push` with `mutable-content` runs a Notification Service Extension on the current Xcode/Simulator; if it does not, the Simulator checks of this task use a real sandbox push through Apple's push console instead
- [x] Shared code: language-explicit wording of an alarm payload (data + app language + clock → title and body), reusing the existing parser and wording, with strings and date words resolved for the given language; tests in the shared test set
- [x] Exported iOS entry point for the extension (listed in the entry-points file), callable from Swift without starting the app's dependency graph or UI
- [x] App language mirrored into the App Group on every change and once at start ("System default" = no entry); group name from the build configuration
- [x] Notification Service Extension target: bundle id and entitlements per configuration, links the shared framework and its resources, reads the language, replaces title and body, keeps the grouping key, delivers the original content on any failure or on timeout
- [x] App entitlements per configuration (push environment development/production, App Group); register for remote notifications at launch. For the iPhone check only, read the APNs device token through a temporary Debug-only log that is never committed
- [x] Fallback texts (title "PollenInfo", body "New pollen notification") in en/de/fr/it in the wrapper's string catalogue
- [x] Privacy manifest: add the App Group defaults reason; re-check the app's and the extension's required-reason APIs
- [x] Measure the extension's peak memory on a real iPhone while it words a notification; record it in the checklist; if over the limit, stop and ask the maintainer
- [x] New checklist rows (wording per language, system default, fallback, memory, side-by-side install); update `.claude/rules/ios-wrapper.md` and `composeApp/CLAUDE.md`

### Acceptance criteria

- [x] Shared tests show the wording for every payload kind, for an unknown kind or pollen type (generic text), for each of the four app languages and for "System default", with "no current reading" times judged in Swiss time — passing on the JVM and on an iOS Simulator
- [x] On the Simulator, with the device in German and the app in English, a pushed levels payload for Zürich (grasses high, birch moderate) shows exactly the title and body the shared English wording test expects for that payload ("Pollen in Zürich" / "Grasses: High · Birch: Moderate")
- [x] On the Simulator, with the app on "System default" and the device in French, the same payload shows the French title and body the shared French wording test expects
- [x] On the Simulator, with the extension's wording made to fail, the notification shows the fallback title and body in the device language
- [x] On a real iPhone, the extension's measured peak memory is recorded in the checklist and is below the extension limit (or the maintainer's decision for fallback B is recorded)
- [x] Signed Debug and Release builds install side by side on the iPhone, each with its own App Group

### Quality gates

- [x] `./gradlew :composeApp:testAndroidHostTest` passes
- [x] `./gradlew :composeApp:compileTestKotlinIosSimulatorArm64` and `./gradlew :composeApp:iosSimulatorArm64Test` pass
- [x] Unsigned `xcodebuild` Debug and Release for the Simulator succeed with no new warning
- [x] No Kotlin compiler warning (the build fails on any)
- [x] The hard-coded-text grep of the quality-gates skill finds no new hit
- [x] No Debug token log is part of the commit (`git diff --cached` shows none)

## Task [02-alarms-delivered-on-iphone]

An iPhone user who allows notifications sees the alarm list, creates a daily report or a threshold
alert, and receives it as a notification worded on the phone (task 01) — also when the app has been
swiped away. The server adds the iOS block to every push message; the iPhone app registers its push
address with the backend through Firebase; notifications show as a banner with sound in the
foreground, are grouped by type and open the app when tapped. Since every platform can now receive
push, the "Push notifications aren't available on this device yet" state is removed end to end.

**Maintainer prerequisite:** APNs auth key uploaded to Firebase; iOS apps (Debug and Release ids)
added to the Firebase project; both `GoogleService-Info.plist` files handed over; a local
`FCM_CREDENTIALS` for the end-to-end run; an Apple-silicon Mac whose Simulator receives real APNs
pushes.

### Implementation steps

- [x] Write the Firebase and APNs-key guide in the operations runbook; ask the maintainer to carry it out
- [x] Server: every push message gets the iOS block (alert push, priority 10, fallback text keys, mutable content, default sound, grouping key = channel, badge 1), data and Android part unchanged; tests
- [x] Wrapper: Firebase Messaging via Swift Package Manager (pinned, resolved file committed, hand-update note in `.claude/rules/build-and-ci.md`); per-configuration Firebase config files committed and copied into the bundle by a build phase
- [x] App delegate: Firebase start-up, APNs token to Firebase, address changes to the shared code; foreground banner with sound
- [x] Shared iOS code: push bridge interface (exported) and an iOS push-address provider over it; address changes forwarded to the existing push-address updater; the entry point takes the bridge
- [x] Remove the push-unavailable state: the "unavailable" push-address result and the iOS provider returning it, the exception, app error, error text and string (all four languages), the Alarms screen and UI-state branch; adjust the existing tests and fakes
- [ ] ~~Determine whether FCM delivers to the iPhone by installation ID; if not, the iPhone sends a registration token; record the outcome in the push rule file~~ *(skipped in part: the iPhone sends its Firebase Installation ID — Firebase iOS 13.2 supports FID registration and deprecates the token APIs; recorded in `.claude/rules/push-and-crash.md`. Delivery by `fid` is confirmed only in the end-to-end run the maintainer skipped on 2026-12-05 — checklist row 56 pending)*
- [x] Rules and docs: "push without text" allows fallback text key names (root `CLAUDE.md`, `server/CLAUDE.md`); "iOS has no push" removed; `.claude/rules/push-and-crash.md` covers push on both platforms (paths widened to `iosApp/**`); `composeApp/CLAUDE.md` bindings; README Alarms row says both platforms
- [x] Checklist rows for every criterion below; rewrite row 31; the iPhone production row "pending until the server change is deployed by the maintainer" if not yet deployed

### Acceptance criteria

- [x] Server tests pin the complete iOS block for both channels (grouping key = channel id) and show the data and Android parts unchanged
- [x] No code, string or test refers to the push-unavailable state (a search finds nothing), and the Alarms view-model and repository tests pass without it
- [x] On the signed Simulator build, after allowing notifications, the Alarms tab shows the alarm list and the create button; with notifications denied, it offers the system settings, and after allowing there and returning, it shows the list *(passed 2026-12-06: end-to-end run 2026-12-06, signed Debug on the iPhone 17 Simulator (iOS 26.2) against the local backend with `FCM_CREDENTIALS`; prompt, list with "Create alarm"; denied → "Open settings" → allowed under Settings → Apps → back to the list — checklist rows 31, 51)*
- [x] On the Simulator against the local backend with `FCM_CREDENTIALS`, a daily report due in the next minute arrives worded in the app language while the app is swiped away *(passed 2026-12-06: end-to-end run 2026-12-06, signed Debug on the iPhone 17 Simulator (iOS 26.2) against the local backend with `FCM_CREDENTIALS`; Simulator de-CH, app English, daily report for Bern at 12:05 arrived in that minute in English with the app closed — checklist row 52)*
- [ ] ~~On the same setup, a threshold alert whose type has reached its level produces exactly one notification across two scheduler runs on the same day~~ *(skipped: no pollen at any station in December 2026, and a threshold alert needs at least "Low" — checklist row 53)*
- [ ] ~~With the app in the foreground, an arriving notification shows as a banner with sound~~ *(skipped in part: end-to-end run 2026-12-06, signed Debug on the iPhone 17 Simulator (iOS 26.2) against the local backend with `FCM_CREDENTIALS` — banner "Pollen in Bern" at 12:28:01 with the app open, listed afterwards; the sound cannot be observed from the UI test — checklist row 54)*
- [ ] ~~Two daily reports and one threshold alert appear in two separate groups in Notification Center, and tapping one opens the app~~ *(skipped in part: daily reports group into one stack; the threshold group needs pollen (none in December); the UI test's taps on lock-screen notifications open nothing, so tapping is left to the maintainer — checklist row 55)*
- [x] After the push address changes (reinstall of the app), the backend's device entry carries the new address and the next alarm still arrives; the address kind used (installation ID or registration token) is recorded *(passed 2026-12-06: end-to-end run 2026-12-06, signed Debug on the iPhone 17 Simulator (iOS 26.2) against the local backend with `FCM_CREDENTIALS`; device entry with a 22-character Firebase Installation ID, after reinstalling a new entry with a new one, and its alarms arrived; address kind recorded in `.claude/rules/push-and-crash.md` — checklist row 56)*
- [ ] ~~On an Android emulator, an alarm due in the next minute still arrives with its usual text (no regression from the iOS block)~~ *(skipped: not run on 2026-12-06 — checklist row 57 pending)*

### Quality gates

- [x] `./gradlew :server:test` passes (Docker)
- [x] `./gradlew :composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64` and `:composeApp:iosSimulatorArm64Test` pass
- [x] `./gradlew :composeApp:checkTranslations` passes (string removed in all four languages)
- [x] `./gradlew :androidApp:lintRelease` passes
- [x] Unsigned `xcodebuild` Debug and Release succeed with no new warning
- [x] The "alarm/ carries no text" and hard-coded-text greps find nothing new; no Kotlin compiler warning

## Task [03-unseen-notification-badge]

The app icon shows how many pollen notifications arrived since the app was last opened. On iPhone,
the extension sets the badge to the number of PollenInfo notifications in Notification Center plus
one, and opening the app resets it to zero while leaving the notifications in place. On Android the
launcher's dot or count is switched on explicitly for both notification types. Also checks that the
Debug and Release builds each receive only their own notifications.

### Implementation steps

- [x] Extension: badge = delivered PollenInfo notifications + 1
- [x] App: badge reset to zero whenever the app becomes active, notifications kept
- [x] Android: badge explicitly enabled on both notification channels
- [x] Update `.claude/rules/push-and-crash.md`, `.claude/rules/ios-wrapper.md` and the checklist rows (badge count, reset, count after reset, Android dot, side-by-side builds)

### Acceptance criteria

- [x] On the signed Simulator build, with the app closed, three pushed notifications show the badge 3 *(passed 2026-12-06: end-to-end run 2026-12-06, signed Debug on the iPhone 17 Simulator (iOS 26.2) against the local backend with `FCM_CREDENTIALS`; three daily reports at 12:20 with the app closed showed badge 3 — checklist row 46)*
- [x] Opening the app removes the badge; the three notifications stay in Notification Center *(passed 2026-12-06: the app opened, badge cleared, the stack still showed 3 — checklist row 47)*
- [ ] ~~After the reset, a fourth notification while the three are still there shows the badge 4~~ *(skipped in part: a foreground alarm arrived between reset and the check, so the next push with the app closed showed badge 5 with five listed — the same "listed + 1" rule, not the literal 4 — checklist row 48)*
- [ ] ~~On an Android emulator with a dot-showing launcher, a pollen notification of each type shows the dot, and swiping it away removes it; `adb shell dumpsys notification` lists both channels with badges enabled~~ *(skipped in part: the dump passed — both channels `mShowBadge=true` on a fresh install — but the dot needs a real FCM delivery (the maintainer's `FCM_CREDENTIALS`; Play-Store emulator images allow no injected message); left for task 02's end-to-end run, checklist row 49)*
- [ ] ~~With Debug and Release installed side by side on the iPhone and an alarm in each, each build shows only its own notification and badge~~ *(skipped: alarms reach the iPhone only after task 02; the maintainer moved it to that run; checklist row 50 pending)*

### Quality gates

- [x] `./gradlew :androidApp:lintRelease` passes
- [x] `./gradlew :composeApp:testAndroidHostTest` passes
- [x] Unsigned `xcodebuild` Debug and Release succeed with no new warning
- [x] No Kotlin compiler warning

## Task [04-crash-reports-from-iphone]

Release builds of the iPhone app report fatal crashes to the same crash console as Android, with
readable frames for the shared Kotlin code (CrashKiOS) and the Swift code, governed by the existing
Settings switch, never in Debug, with symbols uploaded per release and switchable off for offline
builds and CI. As the last task, it also closes the feature: the checklist is complete and no
document still says the iPhone lacks push or crash reporting.

**Maintainer prerequisite:** Crashlytics enabled for the iOS apps in the Firebase console; the
maintainer confirms the crash-console checks.

### Implementation steps

- [x] Wrapper: Firebase Crashlytics via Swift Package Manager; collection disabled in Debug's Info.plist; dSYM debug format in Release
- [x] Crash bridge interface (exported) implemented in Swift; iOS crash reporter over it (available); the existing sync started at app start
- [x] CrashKiOS (Gradle catalog) in the iOS code: unhandled Kotlin exceptions reported as fatal crashes, nothing else
- [x] Build phase "Upload dSYMs" in Release (including the Kotlin framework), skipped by a local switch or on CI
- [x] Privacy manifest declares crash data (not linked, no tracking); runbook: App Store privacy label and the manual crash check
- [x] Extend the Crashlytics privacy grep to the wrapper and iOS code (quality-gates skill, `.claude/rules/push-and-crash.md`); update `composeApp/CLAUDE.md`, `.claude/rules/ios-wrapper.md`, README and the checklist rows
- [x] Final sweep: every checklist row of this feature has a Simulator and iPhone result (or a reason); no rule file, README or checklist still says the iPhone has no push or no crash reporting

### Acceptance criteria

- [x] The iPhone Release app shows the Settings privacy section with the crash-report switch on by default
- [ ] ~~A deliberate test crash in shared Kotlin code (local signed Release build, never committed) appears in the crash console with readable Kotlin frames; one in Swift code likewise; the maintainer confirms both carry no custom keys, user id or logs~~ *(skipped in part: both crashes appear readable — `MainViewController.kt:53` and `scratchSwiftCrash(_:)` at `PollenInfoApp.swift:109`, confirmed by the maintainer on 2026-12-05 with console screenshots; the explicit check of the issues' Keys, Logs and Data tabs is still the maintainer's — checklist row 62)*
- [x] With the switch off, a crash produces no report, also after another restart; a Debug build never reports
- [ ] ~~A Release build with the upload switch off succeeds offline; a build with `CI` set uploads nothing~~ *(skipped in part: with the switch off a signed Release build succeeds and skips the upload, with `CI=1` it skips ("skipped (CI)"), unsigned builds skip too — but the Mac could not be taken offline: that cuts off the assistant's own session; left to `deploy/README.md`, "iPhone: crash reporting", step 7, checklist row 65)*
- [x] The built app's privacy manifest declares crash data as collected, not linked, not for tracking
- [ ] ~~`grep -rniE "no push leg|has no push|iOS has none|isn.t available on this device|not available on this device" CLAUDE.md README.md .claude composeApp/CLAUDE.md server/CLAUDE.md deploy/README.md iosApp/CHECKLIST.md` finds nothing outdated, and every feature row in the checklist has its results~~ *(skipped in part: the grep finds nothing; every row of this feature has a result or a reason, but rows 31 and 46–58 (end-to-end push run, skipped by the maintainer on 2026-12-05) and the iPhone column of rows 59–63 still await their runs)*

### Quality gates

- [x] All gates of the quality-gates skill's "Gradle files, catalog" row: `:composeApp:testAndroidHostTest`, `:composeApp:compileTestKotlinIosSimulatorArm64`, `:composeApp:iosSimulatorArm64Test`, `:composeApp:checkTranslations`, `:androidApp:lintRelease`, `:server:test`, and `:androidApp:assembleRelease -Ppolleninfo.uploadCrashlyticsMapping=false`
- [x] Unsigned `xcodebuild` Debug and Release succeed with no new warning
- [x] The extended Crashlytics privacy grep (Android and iOS) finds nothing
- [x] No Kotlin compiler warning
