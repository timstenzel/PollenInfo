---
name: add-feature-slice
description: Steps for adding a new app feature slice (data/domain/presentation) in :composeApp, mirroring feature/example. Use when creating a new feature package, screen with its ViewModel, or a new API service and repository in the app.
---

# Add a feature slice

The rules behind each step are in `composeApp/CLAUDE.md`; this is the order to apply them.
`feature/example` is the full layering with tests — mirror it, don't extend it. For a real slice
closest to yours, see the list of slices to model on in `composeApp/CLAUDE.md`.

1. **Check `core/` first.** If another feature already has what you need, move it to
   `core/<area>` (same `data/`/`domain/` layering) — a feature never imports another feature.
2. **Domain** — `feature/<name>/domain/`:
   - `model/` plain types, no serialization annotations.
   - `repository/<Name>Repository` interface returning `ch.stenzel.tim.polleninfo.core.result.Result`
     (import it explicitly).
   - `usecase/` classes with `suspend operator fun invoke`.
3. **Data** — `feature/<name>/data/`:
   - `remote/<Name>ApiService(client, baseUrl)`; call `checkSuccess()` before `body()`; map the
     endpoint's own statuses to typed exceptions in the feature's `domain/model/*Failures.kt`.
   - `remote/dto/` DTOs that never leave `data/`; `mapper/XDto.toDomain()`.
   - `repository/<Name>RepositoryImpl` wrapping every call in `safeCall { }` (never `runCatching`).
   - If the feature has its own exceptions, add a `toXAppError()` that handles them and delegates
     the rest to `toAppError()`.
4. **Presentation** — `<Name>UiState` (sealed `Loading` / `Content(…, isRefreshing)` /
   `Error(AppError)`), `<Name>ViewModel` (one `StateFlow`; one-shot actions as a
   `Channel<XEvent>(Channel.BUFFERED)` + `receiveAsFlow()`), `<Name>Screen` collecting with
   `collectAsStateWithLifecycle()`. Form rules go in a pure `XFormState`. Build the screen from the
   shared composables (`TabScreenFrame`/`ScreenFrame`, `StatusCard`, `PillButton`, skeletons) and
   word errors with `AppError.message(context)`.
5. **DI** — `core/di/AppModule.kt`: service `single { XApiService(get(), get(API_BASE_URL)) }`,
   repository `single`, use cases `factory`, ViewModel `viewModel { }`.
6. **Navigation** — a `@Serializable` destination in `Screen` and its `composable<Screen.X>` in
   `AppNavigation`. If it is a tab, follow the `add-tab` skill.
7. **Strings** — every visible word as `<area>_<thing>` in `values`, `values-de`, `values-fr`,
   `values-it` (positional placeholders, the style rules in `composeApp/CLAUDE.md`).
8. **Tests in `commonTest`** (never `androidUnitTest`), backtick names without commas:
   mapper, use case, repository through a real `HttpClient` on `MockEngine`, ViewModel with
   `StandardTestDispatcher` and fake gates for intermediate states; reuse existing fakes.
9. Run the `quality-gates` skill.
