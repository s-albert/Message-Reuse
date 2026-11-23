---

description: "Task list template for feature implementation"
---

# Tasks: Configurable AI Support

**Input**: Design documents from
`/specs/001-ai-support-settings/`

**Prerequisites**: `plan.md`, `spec.md`, `research.md`, `data-model.md`,
`contracts/`, and `quickstart.md`

**Tests**: Included because the specification makes unit tests mandatory in
FR-014 and the project constitution requires tests for every behavior change.

**Organization**: Tasks are grouped by user story so each story can be
implemented and tested independently.

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Prepare dependencies and source/test locations for the feature.

- [X] T001 Update `app/build.gradle.kts` with the current stable Jetpack Compose dependencies and any approved HTTPS client support required by the Gemini-compatible adapter, preserving Android API 26 compatibility.
- [X] T002 [P] Create the feature source/test file locations described in `specs/001-ai-support-settings/plan.md` under `app/src/main/java/at/salbert/messagereuse/` and `app/src/test/java/at/salbert/messagereuse/`.
- [X] T003 [P] Record the new AI settings keys, credential protection assumptions, and user-facing default in `README.md` without documenting any secret or test credential.

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Establish testable state, persistence, credential, and provider
boundaries required by all user stories.

**CRITICAL**: No user story implementation can begin until this phase is
complete.

- [X] T004 Define `AiSupportMode`, local availability states, and immutable settings state in `app/src/main/java/at/salbert/messagereuse/AiSupportSettings.kt`, citing `data-model.md` `AI Support Preference.mode`, `AI Support Preference.localAvailability`, and `AI Support Preference.hasApiKey`.
- [X] T005 Implement mode persistence with missing-value fallback to `NONE` in `app/src/main/java/at/salbert/messagereuse/AiSupportSettings.kt`, citing `data-model.md` `AI Support Preference.mode` and preserving the existing `prefs.db` message keys.
- [X] T006 Implement the Keystore-backed credential store in `app/src/main/java/at/salbert/messagereuse/SecureApiKeyStore.kt`, citing `data-model.md` `API Credential.secret`, `API Credential.validationState`, and `API Credential.maskedValue`; ensure read, replace, delete, decryption failure, and redaction behavior fail safely.
- [X] T007 Define the provider-independent result, failure reasons, and routing contract in `app/src/main/java/at/salbert/messagereuse/AiProvider.kt`, citing `data-model.md` `AI Request.selectedMode`, `AI Request.result`, and `AI Request.outcome`.
- [X] T008 [P] Add foundational unit tests for default mode, mode persistence, corrupted preference fallback, and credential-store delete/read failure behavior in `app/src/test/java/at/salbert/messagereuse/AiSupportSettingsTest.kt` and `app/src/test/java/at/salbert/messagereuse/SecureApiKeyStoreTest.kt`.

**Checkpoint**: Mode state, secure credential storage, and provider contracts
are available as deterministic collaborators.

---

## Phase 3: User Story 1 - Choose an AI Support Mode (Priority: P1) MVP

**Goal**: Let users open Settings after Reorder messages, choose exactly one
AI mode, see local availability, and persist the safe default and selection.

**Independent Test**: With no saved AI settings, open More > Settings, confirm
No AI support is selected, choose Local model and API key modes, and confirm
each selection persists after leaving and reopening Settings.

### Tests for User Story 1

- [X] T009 [P] [US1] Add unit tests for the three allowed modes, mode transitions, local availability states, and No AI default in `app/src/test/java/at/salbert/messagereuse/AiSupportSettingsTest.kt`, citing `data-model.md` `AI Support Preference.mode` and `AI Support Preference.localAvailability`.
- [X] T010 [P] [US1] Add state/validation tests for Settings save, cancel, system-back, and configuration recreation behavior in `app/src/test/java/at/salbert/messagereuse/AiSettingsScreenTest.kt`, covering `data-model.md` `AI Support Preference.mode`.

### Implementation for User Story 1

- [X] T011 [US1] Replace the modified More `PopupMenu` path with a Compose toolbar/menu host in `app/src/main/java/at/salbert/messagereuse/MainActivity.kt` and `app/src/main/java/at/salbert/messagereuse/MoreMenu.kt`, placing `Settings` immediately after `Reorder messages`.
- [X] T012 [US1] Create the Jetpack Compose Settings surface in `app/src/main/java/at/salbert/messagereuse/AiSettingsScreen.kt` with exactly Local model, API key, and No AI support choices, selected-state rendering, local availability status, and accessible labels.
- [X] T013 [US1] Connect the Compose More-menu path and Settings surface to `MainActivity.kt`, persist mode changes through `AiSupportSettings.kt`, and default missing settings to No AI support as specified by `data-model.md` `AI Support Preference.mode`.
- [X] T014 [US1] Add asynchronous local availability refresh and non-blocking status/error presentation in `app/src/main/java/at/salbert/messagereuse/LocalAiProvider.kt` and `app/src/main/java/at/salbert/messagereuse/AiSettingsScreen.kt`, citing `data-model.md` `AI Support Preference.localAvailability`; do not change the selected mode on availability failure.

**Checkpoint**: User Story 1 is independently usable and demonstrates the
safe default, menu placement, mode persistence, and local status behavior.

---

## Phase 4: User Story 2 - Use AI According to the Selected Mode (Priority: P2)

**Goal**: Route the existing message optimization action only to the provider
chosen by the user, with no silent fallback and safe failure states.

**Independent Test**: Supply fake local, API, unavailable, missing-key, and
disabled providers; invoke the existing AI action for each mode and confirm
only the selected provider is eligible and failures preserve the preference.

### Tests for User Story 2

- [X] T015 [P] [US2] Add provider-routing unit tests for Local model, API key, and No AI support in `app/src/test/java/at/salbert/messagereuse/AiProviderRoutingTest.kt`, citing `data-model.md` `AI Request.selectedMode` and `AI Request.outcome`.
- [X] T016 [P] [US2] Add request/result sanitization and user-safe failure tests in `app/src/test/java/at/salbert/messagereuse/AiProviderRoutingTest.kt`, citing `data-model.md` `AI Request.sourceText` and `AI Request.result`; prove credentials and raw exception text are excluded.

### Implementation for User Story 2

- [X] T017 [US2] Extract the existing Gemini Nano call into `app/src/main/java/at/salbert/messagereuse/LocalAiProvider.kt`, preserving `AiOptimizer` prompt construction and sanitization and citing `data-model.md` `AI Request.result` and `AI Request.outcome`.
- [X] T018 [US2] Implement the Gemini-compatible API-key adapter in `app/src/main/java/at/salbert/messagereuse/GeminiApiProvider.kt`, sending the protected credential via `x-goog-api-key` and letting Gemini authenticate it during the AI request, handling network/provider/rate-limit failures, and citing `data-model.md` `API Credential.secret` and `AI Request.outcome`.
- [X] T019 [US2] Implement explicit mode routing in `app/src/main/java/at/salbert/messagereuse/AiProvider.kt`, preventing requests and credential access for `NONE`, refusing local-to-online fallback, and citing `data-model.md` `AI Request.selectedMode`.
- [X] T020 [US2] Replace direct AI calls and availability-only button gating in `app/src/main/java/at/salbert/messagereuse/MainActivity.kt` with the provider router, progress state, and sanitized user-safe errors from `contracts/ai-support.md`.

**Checkpoint**: User Stories 1 and 2 work independently; the existing AI
action follows the selected mode and never silently changes providers.

---

## Phase 5: User Story 3 - Safely Manage the API Key (Priority: P3)

**Goal**: Let users add, replace, mask, and remove the API credential without
leaking it or leaving stale authorization active.

**Independent Test**: Save a disposable valid key, reopen Settings, replace it,
remove it, switch to No AI support, and confirm the old key cannot authorize a
future request.

### Tests for User Story 3

- [X] T021 [P] [US3] Add API-key validation tests for empty, whitespace-only, malformed, excessively long, valid, and provider-rejected values in `app/src/test/java/at/salbert/messagereuse/SecureApiKeyStoreTest.kt`, citing `data-model.md` `API Credential.validationState`.
- [X] T022 [P] [US3] Add masking, replacement, removal, and no-retained-access tests in `app/src/test/java/at/salbert/messagereuse/AiSupportSettingsTest.kt`, citing `data-model.md` `API Credential.secret` and `API Credential.maskedValue`.

### Implementation for User Story 3

- [X] T023 [US3] Add API-key entry, masked existing-key state, validation messages, replace, and remove controls to `app/src/main/java/at/salbert/messagereuse/AiSettingsScreen.kt`, citing `data-model.md` `API Credential.maskedValue` and `API Credential.validationState`.
- [X] T024 [US3] Connect API-key save and removal actions to `SecureApiKeyStore.kt` and `AiSupportSettings.kt`, clearing the credential when No AI support is selected as required by `data-model.md` `API Credential.secret`.
- [X] T025 [US3] Redact API-key values and provider exception details from all UI errors, toasts, logs, and diagnostics in `app/src/main/java/at/salbert/messagereuse/MainActivity.kt`, `GeminiApiProvider.kt`, and `SecureApiKeyStore.kt`.
- [X] T026 [US3] Preserve Settings state and credential-operation errors across configuration changes and system back navigation in `app/src/main/java/at/salbert/messagereuse/AiSettingsScreen.kt`, without changing the saved mode on failed operations.

**Checkpoint**: All user stories are independently functional and credential
management is safe, reversible, and testable.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Validate the complete feature, documentation, accessibility, and
security requirements.

- [X] T027 [P] Update `README.md` with the No AI default, local-model availability behavior, API-key privacy guidance, and provider/network caveats.
- [X] T028 [P] Add accessibility, dark-theme, large-text, and back-navigation acceptance coverage for `app/src/main/java/at/salbert/messagereuse/AiSettingsScreen.kt` and document any platform limitation.
- [X] T029 [P] Review `app/src/main/java/at/salbert/messagereuse/` for secret logging, raw provider errors, and unintended fallback paths; remove or sanitize every finding.
- [X] T030 Run `gradlew.bat testDebugUnitTest lintDebug assembleDebug` from the repository root and resolve failures without weakening the feature requirements.
- [ ] T031 Run the manual scenarios in `specs/001-ai-support-settings/quickstart.md` on a supported device/emulator and record any unresolved environment-specific limitation in `README.md`.
- [X] T032 [P] Document public APIs, persistence invariants, security assumptions, and user-visible mode behavior in `app/src/main/java/at/salbert/messagereuse/AiSupportSettings.kt`, `AiProvider.kt`, `SecureApiKeyStore.kt`, `MoreMenu.kt`, and `AiSettingsScreen.kt` using concise KDoc and implementation comments where the rationale is non-obvious.

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies; T002 and T003 can run in parallel after
  T001 identifies the final dependency set.
- **Foundational (Phase 2)**: Depends on Setup; blocks all user stories.
- **User Story 1 (Phase 3)**: Depends on Foundational and is the MVP.
- **User Story 2 (Phase 4)**: Depends on Foundational and the mode state from
  User Story 1 for Activity integration; its provider tests can start after
  Foundational.
- **User Story 3 (Phase 5)**: Depends on Foundational and the Settings surface
  from User Story 1; credential tests can start after Foundational.
- **Polish (Phase 6)**: Depends on all selected user stories.

### User Story Dependencies

```text
Phase 1 -> Phase 2 -> US1 -> US2
                    \-> US3
US2 and US3 may proceed in parallel after US1's Settings surface is stable.
```

### Parallel Opportunities

- T002, T003 can run in parallel after T001.
- T008 can run in parallel with foundational implementation once the interfaces
  are agreed.
- T009 and T010 can run in parallel.
- T015 and T016 can run in parallel; T017 and T018 can then proceed in
  parallel before T019/T020 integration.
- T021 and T022 can run in parallel.
- T027, T028, T029, and T032 can run in parallel before T030/T031.

## Parallel Examples

### User Story 1

```text
Task: T009 Add mode and availability state tests in AiSupportSettingsTest.kt
Task: T010 Add Settings state tests in AiSettingsScreenTest.kt
```

### User Story 2

```text
Task: T015 Add provider-routing tests in AiProviderRoutingTest.kt
Task: T016 Add sanitization and safe-failure tests in AiProviderRoutingTest.kt
Task: T017 Extract LocalAiProvider.kt
Task: T018 Implement GeminiApiProvider.kt
```

### User Story 3

```text
Task: T021 Add API-key validation tests in SecureApiKeyStoreTest.kt
Task: T022 Add masking/replacement/removal tests in AiSupportSettingsTest.kt
```

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Setup and Foundational phases.
2. Complete User Story 1.
3. Run its independent tests and confirm menu placement, No AI default,
   persistence, and local availability status.
4. Stop for review/demo before enabling online requests.

### Incremental Delivery

1. Add User Story 2 after the mode state and Settings surface are stable.
2. Add User Story 3 and complete credential security review.
3. Run cross-cutting validation and the quickstart scenarios.
4. Deliver only after unit tests, lint, build, and security checks pass.

## Notes

- `[P]` tasks touch different files and have no dependency on incomplete work.
- `[US1]`, `[US2]`, and `[US3]` map tasks to the prioritized stories in
  `spec.md`.
- Every constrained data-model field is cited by `data-model.md` and its exact
  `Entity.field` in at least one implementing task.
- Tests are requirements-driven and must remain deterministic; disposable API
  credentials are never committed.

## Phase 7: Convergence

- [X] T033 Preserve the Compose Settings route, unsaved API-key input, and
  operation errors across Activity recreation and system back navigation using
  established Activity/Compose state restoration patterns, covering FR-013 and
  Constitution II (partial, CRITICAL).
- [X] T034 Add deterministic focused tests for mode persistence, credential
  removal and no-retained-access behavior, provider-failure preference
  preservation, and sanitized failure output, covering FR-014 and Constitution
  IV (partial, CRITICAL).
- [X] T035 Enforce local credential input safety per FR-008 without a required
  prefix or fixed length; accept opaque standard and authorization keys and
  leave authentication to Gemini during AI requests. Cover unsafe input and
  sanitized provider rejection separately (partial, HIGH).
- [X] T036 Add KDoc for the public `AiSettingsScreen` composable and document its
  user-visible behavior plus lifecycle/state invariants, covering Constitution
  III (partial, CRITICAL).
- [X] T037 Add focused Compose UI acceptance coverage for More-menu ordering,
  accessible labels, dark/large-text layout, and Settings back navigation,
  covering US1/AC1, FR-013, and T028 (partial, MEDIUM).

## Phase 8: Convergence

- [X] T038 Prevent credential reads whenever the selected mode is not `API_KEY`
  and add a deterministic test proving No AI support performs no credential
  access, covering the provider-boundary storage decision and FR-009
  (contradicts, CRITICAL).

## Phase 9: Convergence

- [X] T039 Preserve the `hasApiKey` derived-state invariant for credentials
  retained while `LOCAL` is selected without reading secret material outside
  `API_KEY` mode, using non-secret presence metadata and focused tests per
  `data-model.md` `AI Support Preference.hasApiKey` (partial, HIGH).

## Credential validation regression (2026-11-23)

- [X] Remove the legacy `AIza` regex restriction while retaining empty,
  whitespace, 4096-character size, and printable-ASCII checks.
- [X] Add synthetic authorization-key coverage for cleaning, saving, mode
  selection, and masking, plus unsafe-header rejection coverage.
- [X] Run `gradlew.bat :app:testDebugUnitTest`: all 25 unit tests passed.
- Live authentication with disposable keys remains part of T031/T040; the
  regression run did not exercise a real credential.

## Secure credential save regression (2026-11-23)

- [X] Initialize AES-GCM encryption without caller-provided IV parameters and
  persist the Keystore-generated `Cipher.iv` with authenticated ciphertext,
  preserving the existing payload layout and randomized-encryption policy.
- [X] Add `SecureApiKeyStoreDeviceTest` for synthetic credential save/read,
  reopening, replacement, and removal using test-package preferences, and
  configure `androidx.test.runner.AndroidJUnitRunner` in `app/build.gradle.kts`.
- [X] Run `gradlew.bat :app:testDebugUnitTest :app:assembleDebugAndroidTest`:
  successful. This verifies host tests and test APK compilation, not device
  execution of the Keystore regression.
- [ ] Complete `SecureApiKeyStoreDeviceTest` on a responsive device/emulator.
  The attempted connected run was stopped after offline/unresponsive emulator
  connectivity prevented completion. See `quickstart.md` for the focused command.

## Model discovery and optimization progress (2026-11-23)

- [X] Discover paginated models per optimization and select an advertised stable
  text Flash model supporting `generateContent`, preferring Flash-Lite and
  newer versions without switching providers (FR-016).
- [X] Separate authorization, model, quota, service, transport, and malformed
  response failures and extend HTTP mapping tests (FR-017).
- [X] Add `GeminiModelDiscoveryTest` for selection and paginated discovery plus
  generation against a local HTTP server. All 27 unit tests and the debug build
  passed via `:app:testDebugUnitTest :app:assembleDebug`.
- [X] Add an accessible indeterminate horizontal progress bar above the editor
  inputs, driven by `isAiOptimizing`, visible until success/failure cleanup;
  retain processing-time action disabling and remove the start toast (FR-015).
- [X] Run `:app:assembleDebug` after the progress-bar change: successful.
- [ ] Verify progress visibility and cleanup for slow success/failure responses
  on a device, and verify live model discovery and generation with a disposable
  key using the updated quickstart scenarios.

## Phase 10: Convergence

- [ ] T040 Run the manual quickstart scenarios on a supported Android
  device/emulator and record any environment-specific limitation in `README.md`
  per T031 and SC-002–SC-005 (partial, MEDIUM).
