## Task [01-use-getorput-result]

Rewrite the one test line Kotlin 2.5 reports as an unused return value, so that the server's tests
compile without a warning on 2.4.21 and on 2.5.0. Behaviour unchanged, nothing suppressed.

### Implementation steps

- [x] In `SecurityTest.kt`, `RecordingUserStore.existing`: replace `accounts.getOrPut(EXISTING) { … }` with `if (EXISTING !in accounts) accounts[EXISTING] = …`

### Acceptance criteria

- [x] `grep -rn 'getOrPut' server/src` finds no call whose result is dropped *(no `getOrPut` left in `server/src`)*
- [x] With `kotlin = "2.5.0"` set locally (not committed), `./gradlew :server:test` compiles without a warning and passes *(`--rerun-tasks`: no `w:`/`e:` line, 620 tests, 0 failures; catalog restored to 2.4.21)*

### Quality gates

- [x] `./gradlew :server:test` passes on Kotlin 2.4.21 *(`--rerun-tasks`, no warning)*
