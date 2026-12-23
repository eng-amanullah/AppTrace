---
name: android-screen-architecture
description: >-
  Enforces the project's Android Compose screen architecture and coding style.
  Every feature screen package contains `composable/` (one composable per file with Light/Dark previews),
  `contract/` (State + sealed interface Event), and `ui/` (`<Name>Screen.kt` route without previews,
  `<Name>Content.kt` stateless UI with previews, and `<Name>ViewModel.kt` holding all business logic),
  with explicit named parameters on every possible call and clean multi-line formatting.
---

# Android Screen Architecture & Named Parameter Standard

Use this skill whenever creating, refactoring, or reviewing any screen or composable in this repository.

## 1. Required Package Layout Per Feature Screen

Every screen module under `feature/<name>/src/main/kotlin/com/apptrace/feature/<name>/` MUST follow this exact layout:

```text
feature/<name>/
  composable/
    <ComponentA>.kt        # Exactly ONE @Composable per file + Light & Dark @Preview
    <ComponentB>.kt        # Exactly ONE @Composable per file + Light & Dark @Preview
  contract/
    <Name>Contract.kt      # Top-level data class <Name>State + sealed interface <Name>Event (no object wrapper)
  ui/
    <Name>Screen.kt        # Stateful route ONLY: owns ViewModel, collects state, passes to Content. NO @Preview.
    <Name>Content.kt       # Pure stateless UI: receives State, emits Event. MUST have Light & Dark @Preview.
    <Name>ViewModel.kt     # Extends ViewModel(), holds ALL business logic, exposes StateFlow<State> + onEvent(Event).
```

## 2. Responsibilities & Boundaries

1. **`contract/<Name>Contract.kt`**
   - Defines top-level types (no `object` wrapper):
     - `data class <Name>State(...)` — immutable UI state for the screen.
     - `sealed interface <Name>Event` — all user intents/actions handled by the ViewModel.
2. **`ui/<Name>ViewModel.kt`**
   - Extends `androidx.lifecycle.ViewModel()`.
   - Zero Compose imports (`androidx.compose.*` is forbidden in ViewModels).
   - Owns ALL business logic: filtering, grouping, pagination, validation, state transitions, and intent dispatch.
   - Exposes:
     - `val state: StateFlow<<Name>State>`
     - `fun onEvent(event: <Name>Event)`
3. **`ui/<Name>Screen.kt`**
   - Stateful route ONLY.
   - Instantiates the ViewModel (`viewModel()`), collects `state` (`collectAsState()`), handles lifecycle/system hooks (`BackHandler`, permission launchers, `DisposableEffect`), and delegates rendering to `<Name>Content`.
   - **Never** add `@Preview` functions in `<Name>Screen.kt`.
4. **`ui/<Name>Content.kt`**
   - Pure stateless UI composable.
   - Receives immutable `<Name>State` (and any read-only inputs) and emits `<Name>Event` via `onEvent`.
   - Contains **no** business logic or ViewModel references.
   - **Must** include Light and Dark `@Preview` functions inside the same file.
5. **`composable/<Component>.kt`**
   - One component per file — never bundle multiple unrelated composables in a single file.
   - Reuse shared widgets from `:core:ui` (`CommonBadge`, `CommonButton`, `CommonOutlinedButton`, `CommonCard`, `CommonEmptyState`, `CommonScaffold`, `CommonSearchField`, `CommonTabBar`, `CommonBottomSheet`).
   - Every component file **must** include its own Light and Dark `@Preview` functions.
   - All static user-facing strings MUST use `stringResource(id = R.string.apptrace_...)` in both `values/strings.xml` and `values-bn/strings.xml`.

## 3. Explicit Named Parameters & Formatting

- **Always pass named parameters** on every Kotlin, Compose, and ViewModel call whenever Kotlin allows it — **even when there is only 1 parameter**:
  - `Text(text = "Hello")` (not `Text("Hello")`)
  - `Icon(imageVector = Icons.Rounded.Add, contentDescription = null)`
  - `stringResource(id = R.string.apptrace_filter_all)`
  - `remember(key1 = log.path) { viewModel.endpointPathFor(log = log) }` (not `remember(log.path) { ... }`; use `key1`, `key2`, `key3` for 1–3 keys, or vararg/named `keys` where applicable)
  - `LaunchedEffect(key1 = value) { ... }` / `DisposableEffect(key1 = value) { ... }`
  - `mutableStateOf(value = false)` / `mutableIntStateOf(value = 0)`
  - `viewModel.onEvent(event = FeedEvent.LoadMore(pageIndex = pageIndex, totalCount = items.size))` — named arguments work on `viewModel.onEvent(...)` because it is a regular Kotlin function.
  - **Exception — function-type callbacks (`(T) -> Unit`):** Do NOT pass named arguments when invoking a callback/lambda parameter such as `onEvent: (<Name>Event) -> Unit`, `onIntent: (InspectorIntent) -> Unit`, `onClick`, etc. (Kotlin does not allow named arguments on function-type invocations). Call them positionally: `onEvent(FeedEvent.LoadMore(...))`, `onIntent(InspectorIntent.CloseDetail)`.
  - `modifier = Modifier.padding(all = 12.dp)` / `Modifier.size(size = 18.dp)`
  - `viewModel.endpointPathFor(log = log)` (all ViewModel, helper, and domain function calls too)
  - Inside ViewModel `onEvent(...)` handlers and internal calls: ALWAYS name every argument (e.g., `editMock(rule = event.rule)`, `saveMock(rule = event.rule, onIntent = event.onIntent)`, `toggleMock(id = event.id, onIntent = event.onIntent)` — never `editMock(event.rule)`).
- **Do NOT use `Spacer(...)`:** always use `Modifier.padding(...)` or `Arrangement.spacedBy(space = ...)` for spacing between elements.
- **Spacing & size scale:** use even `dp` values following the `2, 4, 6, 8, 10, 12, 14, 16, ...` step pattern (avoid odd values like `3.dp`, `5.dp`, `7.dp`, `9.dp`, `15.dp`, except `1.dp` hairline borders and `CircleShape`/`RoundedCornerShape(size = 999.dp)` pills).
- **Format multi-parameter calls** across multiple lines with 4-space indentation and trailing commas.
- **Reuse shared constants, extensions, and utilities (never duplicate literals or helpers):**
  - Constants from `:core:common`: `AppTraceConstants` (`DEFAULT_PAGE_SIZE`, `SLOW_REQUEST_THRESHOLD_MS`, `REDACTED_PLACEHOLDER`, `CORRELATION_HEADER_KEYS`, `HTTP_METHODS`, `MOCK_HTTP_METHODS`, `DEFAULT_REDACTED_HEADERS`, etc.).
  - Extensions from `:core:common`: `StringExtensions` (`containsIgnoreCase`, `equalsIgnoreCase`, `containsAnyIgnoreCase`, `normalizeKey`, `countMatchesIgnoreCase`, `escapeSingleQuotes`, `isJsonCandidate`, `safeFileSlug`, `truncateWithNotice`) and `MapExtensions` (`redactKeysCaseInsensitive`).
  - Utilities from `:core:common`: `UrlUtils` (`extractHost`, `extractPathWithQuery`, `stripQuery`, `parseQueryParams`, `isHttps`), `AppTraceFormat`, `CurlFormatter`.
  - Compose/UI extensions from `:core:ui/extensions`: `LazyListExtensions` (`animateScrollToCenter`), `ModifierExtensions`.
  - Always put new pure-Kotlin reusable helpers/constants/extensions in `:core:common` and Compose-only helpers in `:core:ui/extensions`.

## 4. Verification Checklist

Before finishing any screen edit:
- [ ] `composable/` has one composable per file, each with Light & Dark `@Preview`.
- [ ] `contract/<Name>Contract.kt` defines top-level `<Name>State` and `<Name>Event` (no `object` wrapper).
- [ ] `ui/<Name>ViewModel.kt` holds all business logic (no Compose imports).
- [ ] `ui/<Name>Screen.kt` has NO `@Preview` and delegates UI to `<Name>Content`.
- [ ] `ui/<Name>Content.kt` is stateless and includes Light & Dark `@Preview`.
- [ ] All possible calls use explicit named parameters and clean multi-line formatting.
- [ ] Zero `Spacer(...)` usages — spacing uses `Modifier.padding(...)` or `Arrangement.spacedBy(space = ...)`.
- [ ] No duplicate stale `*ViewModel.kt` or old root-level screen files remain.
- [ ] Shared constants, extensions, and utilities from `:core:common` / `:core:ui/extensions` are reused (no duplicated literals or helper blocks).
- [ ] All imports in `:apptrace/src/main/kotlin/com/apptrace/AppTrace.kt` match the new `ui/` package paths.

## 5. SDK API Parity + Debug/Release Safety (Mandatory)

When editing public SDK APIs (`com.apptrace.AppTrace`) or sample wiring:

- **Keep `:apptrace` and `:apptrace-no-op` API signatures in lockstep** (same function names, params, defaults, and return types).
- `:sample` must compile in both variants:
  - `debugImplementation(project(":apptrace"))`
  - `releaseImplementation(project(":apptrace-no-op"))`
- Never make sample release compile depend on debug-only internals (for example, importing theme/helpers that only come transitively from `:apptrace`).
- Release (`:apptrace-no-op`) must remain side-effect-free:
  - no interception/mocking logic,
  - no crash/ANR hooks,
  - no notification/bubble behavior,
  - no DB/event persistence side effects.
- Manifest/permission behavior must stay debug-safe:
  - release path must not force inspector permissions or runtime hooks into production behavior.

## 6. Validation Commands After SDK or Screen Changes

Run the smallest relevant checks:

- Screen/UI refactor only: relevant module unit tests + compile.
- SDK surface or variant wiring changes:
  - `./gradlew :sample:assembleDebug`
  - `./gradlew :sample:assembleRelease`
  - targeted tests for touched modules (for example `:core:network:testDebugUnitTest`).

Treat the task as incomplete until debug and release sample variants compile successfully.
