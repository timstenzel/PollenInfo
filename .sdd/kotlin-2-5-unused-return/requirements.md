# Kotlin 2.5 unused return value — Requirements

## Problem Statement

Dependabot proposes Kotlin 2.5.0 (#43), and its server gate fails. Kotlin 2.5 reports an unused
return value of a function whose result should be used, and compiler warnings fail the build. One
line in the server's tests ignores the result of `getOrPut`: `RecordingUserStore.existing` in
`server/src/test/kotlin/ch/stenzel/tim/polleninfo/server/plugins/SecurityTest.kt` creates the test
account with `accounts.getOrPut(EXISTING) { … }` and drops the returned credentials. Nothing else in
the apps, the server, the website or the store texts warns on 2.5.0 (all gates pass locally with
this line changed).

## Solution

Write that line as "add the account when it is missing" (`if (EXISTING !in accounts) accounts[EXISTING]
= …`), which states the intent and has no result to ignore. The behaviour is unchanged: the account
is created on first use and kept afterwards. No warning is suppressed. The change compiles on the
current Kotlin 2.4.21 as well, so it can be merged into `develop` before Dependabot's Kotlin pull
request, which then passes once rebased.

## User Stories

1. As the maintainer, I want the server's tests to compile without warnings on Kotlin 2.5, so that Dependabot's Kotlin 2.5.0 pull request can pass CI and be merged.
2. As the maintainer, I want the fix without a suppressed warning, so that "warnings fail the build" keeps its meaning.
3. As the maintainer, I want the fix separate from the version bump, so that it can be merged first and the bump stays Dependabot's.

## User Acceptance Tests

1. Given this branch on Kotlin 2.4.21, when the server tests run, then they all pass.
2. Given this branch with Kotlin raised to 2.5.0 locally, when the server tests run, then they compile without a warning and all pass.

## Out of Scope

- Raising Kotlin to 2.5.0 (Dependabot's #43).
- Any other Dependabot pull request.

## Further Notes

- The warning: `SecurityTest.kt:619:18 Unused return value of 'getOrPut'.` (CI run of #43 on 2026-12-12).
