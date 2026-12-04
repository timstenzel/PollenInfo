---
name: verify-acceptance
description: Verify a finished implementation against its acceptance criteria and capture evidence for each one — a passing test, or visual evidence (emulator screenshot, accessibility tree, pixel sample). Use after implementing a task from .sdd/<name>/tasks.md and before ticking its acceptance criteria or committing it, or when asked to prove a feature works.
---

# Verify acceptance criteria

Every acceptance criterion of a task gets **its own evidence**, recorded beside it in
`.sdd/<name>/tasks.md`. A criterion is ticked only when the evidence shows it holds; "the code looks
right" is not evidence. Run the `quality-gates` skill as well; it covers the task's
**Quality gates** list, while this skill covers its **Acceptance criteria**.

## 1. Plan the evidence

Read the task's `### Acceptance criteria` (and the matching User Acceptance Tests in
`requirements.md`). For each criterion choose the strongest evidence that can prove it:

| Criterion is about | Evidence |
| --- | --- |
| Logic, state, mapping, wording choice, API contract, boundaries | A **test** in `commonTest` / `server/src/test` that fails without the change (name the test) |
| Layout, colour, visibility, what the screen shows in a state | **Screenshot** on the emulator, looked at with `Read`, plus pixel samples for colours |
| Accessibility (labels, roles, focus stops, headings) | **`uiautomator dump`** node attributes (content-desc, clickable, checkable, checked) |
| Behaviour across a flow (tap → navigate, resume, back) | Screenshots **before and after** each step, with the `adb` steps listed |
| Server behaviour | A route/store test; for a running stack, the `curl` request and the status/body |
| iOS | `:composeApp:iosSimulatorArm64Test` for shared logic; for what the iPhone shows, the `iosApp` Debug build on a Simulator (`xcrun simctl io booted screenshot`, looked at with `Read`) and the matching row of `iosApp/CHECKLIST.md` |

Prefer a test whenever one can prove the criterion. A screenshot proves only what is on that
screen, at that moment.

## 2. Test evidence

- If no existing test proves the criterion, write one (rules in root `CLAUDE.md`, Testing). Pin
  boundaries from both sides.
- Run the narrowest task that includes it, e.g.
  `./gradlew :composeApp:testAndroidHostTest --tests '*AlarmsViewModelTest'` or
  `./gradlew :server:test --tests '*AlarmRoutesTest'`, and confirm in the output that it ran and
  passed (a filter that matches nothing also "passes").
- Evidence note: the test class and the test name(s).

## 3. Visual evidence (Android emulator)

**Setup**

```sh
emulator -list-avds                       # Medium_Phone_37 (API 37), _Android_11, _Android_12
emulator -avd Medium_Phone_37 -no-snapshot-save &   # run in the background
adb wait-for-device
docker compose -f deploy/compose.dev.yaml up -d     # database
./gradlew :server:run                               # backend on :8080, run in the background
./gradlew :androidApp:installDebug
adb shell pm grant ch.stenzel.tim.polleninfo.debug android.permission.ACCESS_LOCAL_NETWORK  # API 37, after every fresh install
adb shell monkey -p ch.stenzel.tim.polleninfo.debug 1   # launch
```

A fresh state (onboarding, permissions never asked): `adb shell pm clear ch.stenzel.tim.polleninfo.debug`
then grant again.

**Capture** — into the git-ignored `captures/<name>/<task-id>/`, one file per criterion and
variant (`03-map-dark.png`):

```sh
mkdir -p captures/<name>/<task-id>
adb exec-out screencap -p > captures/<name>/<task-id>/<file>.png
adb shell uiautomator dump /sdcard/ui.xml && adb exec-out cat /sdcard/ui.xml > captures/<name>/<task-id>/<file>.xml
```

**Look at every screenshot with `Read`** and state what it shows; a capture nobody looked at is no
evidence. Find tap coordinates from the `bounds` in the dump, never by guessing:
`adb shell input tap <x> <y>`, `adb shell input swipe …`, `adb shell input keyevent KEYCODE_BACK`.

**Variants** — capture each one a criterion names, and by default light and dark for any visual
change:

| Variant | Command |
| --- | --- |
| Dark / light | `adb shell cmd uimode night yes` / `no` |
| Language | `adb shell cmd locale set-app-locales ch.stenzel.tim.polleninfo.debug --locales de` (`fr`, `it`, `en`) |
| Large font | `adb shell settings put system font_scale 1.3` (reset to `1.0` afterwards) |
| Old Android | `Medium_Phone_Android_11` / `_12` (e.g. no blur below 12) |
| Notifications | `adb shell pm revoke … android.permission.POST_NOTIFICATIONS`; `adb shell cmd notification …` |

**Colours** — sample the pixel instead of judging by eye, and compare it with the palette value in
`:theme`:

```sh
python3 -I .claude/skills/verify-acceptance/pixel.py <png> <x> <y> [<x> <y> ...]   # -> "x,y #RRGGBB"
```

Sample the inside of a shape, away from anti-aliased edges.

**States you cannot reach naturally** (stale reading, server error, ten alarms): reach them through
the real system — stop the backend for an error, create the alarms through the API, wait for or
point at a station whose reading is genuinely old — and say how. Never change app code just to
capture a screenshot.

Restore the emulator afterwards (night mode, locale, font scale, permissions).

## 4. Record the result in `tasks.md`

Follow the format the existing `.sdd/*/tasks.md` files use:

- **Met:** tick it and add the evidence in italics behind it:
  `- [x] … *(AlarmsViewModelTest: \`a later non-enabled state returns to PermissionRequired\`)*`
  `- [x] … *(Medium_Phone_37, 1080×2400: screenshots light and dark; Payerne dot and bar both \`#B4500F\` / \`#F08135\`)*`
- **Partly provable** (e.g. TalkBack speech, which cannot be captured over `adb`): leave it
  unticked, strike it through, and say what was verified and what still needs a person:
  `- [ ] ~~…~~ *(skipped in part: content-desc "Alarms" on the tab node in the uiautomator dump; spoken output needs a manual listen)*`
- **Not met:** leave it unticked and fix the implementation, then verify again. Never weaken a
  criterion to fit the result; if the criterion itself is wrong, ask the maintainer.

Screenshots stay in `captures/` (never committed). Name the ones the reviewer should look at in
the handover's **Quality gates** / **For the reviewer** sections, together with every criterion
left for a manual check.

## 5. Report

End with a table: criterion → evidence → result (met / partly / not met), then the paths of the
captures. Don't claim more than the evidence shows.
