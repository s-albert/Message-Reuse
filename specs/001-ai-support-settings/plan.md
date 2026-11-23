# Implementation Plan: Configurable AI Support

**Branch**: `001-ai-support-settings` | **Date**: 2026-11-23 | **Spec**:
[spec.md](./spec.md)

**Input**: Feature specification from
`/specs/001-ai-support-settings/spec.md`

## Summary

Add a Settings item immediately after Reorder messages. The settings flow will
persist one of three modes: Local model, API key, or No AI support. The existing
Gemini Nano implementation will become the local provider; API-key mode will
use a provider boundary with a Gemini-compatible online adapter; and No AI
support will disable requests and clear stored credentials. Non-secret
preferences will remain in the existing private preferences area, while the
API key will use Android Keystore-backed protection. The More-menu toolbar path
and Settings surface will use Jetpack Compose as required by the constitution;
the existing message list and editor remain programmatic Android Views where
they are not modified by this feature.

## Technical Context

**Language/Version**: Kotlin 2.3.0, JVM 21

**Primary Dependencies**: Android Gradle Plugin 9.5.2, Android SDK 36, existing
ML Kit GenAI Prompt/Gemini Nano integration, Kotlin Coroutines 1.11.0, Jetpack
Compose libraries aligned with the current project toolchain, and Android
Keystore APIs

**Storage**: Private `SharedPreferences` file `prefs.db` for the non-secret
AI mode; Android Keystore-backed encrypted storage for the API key. Existing
message JSON and migration behavior remain unchanged.

**Testing**: JUnit 4 unit tests with fakes for preference storage, credential
storage, local availability, and provider selection; Gradle unit tests, lint,
and debug build validation

**Target Platform**: Android API 26 through API 36; JDK 21

**Project Type**: Native Android mobile application

**Performance Goals**: Settings opens within 500 ms excluding asynchronous
local-model availability checks; changing modes does not block the UI; AI
requests expose progress and complete or fail with a user-safe result

**Constraints**: No network request or credential use in No AI support mode;
no silent provider fallback; API keys must never be logged or displayed in
full; local availability checks must be asynchronous; existing message data
and in-place upgrades must remain compatible

**Scale/Scope**: Single-user local mobile app; one active AI mode and at most
one stored API credential per installation; no provider catalog or multi-account
management in this feature

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- **Security-First**: PASS. The design isolates provider selection, clears the
  key when No AI support is selected, uses protected credential storage, and
  requires sanitized errors.
- **Kotlin and Jetpack Compose**: PASS. Kotlin is used throughout, and both the
  modified More-menu toolbar path and new Settings surface are planned in
  Compose. Unmodified message-list and editor Views remain an explicit
  compatibility boundary.
- **Fully Documented Code**: PASS. Public data contracts, persistence
  invariants, user-visible mode behavior, and security assumptions are included
  in the design artifacts and are assigned an explicit implementation
  documentation task.
- **Mandatory Unit Testing**: PASS. The plan includes deterministic tests for
  mode transitions, validation, persistence, provider routing, and failure
  handling.
- **Dependency Currency and Integrity**: PASS with verification required.
  Compose and any networking support must use current stable, trusted
  dependencies and pass build, unit-test, and lint validation.
- **Technical Constraints and Workflow**: PASS. Existing message storage is
  preserved, the default is safe, and security/compatibility review is required.

No constitution violations require complexity tracking.

## Project Structure

### Documentation (this feature)

```text
specs/001-ai-support-settings/
├── plan.md
├── research.md
├── data-model.md
├── contracts/
│   └── ai-support.md
├── quickstart.md
└── tasks.md
```

### Source Code (repository root)

```text
app/
├── src/main/java/at/salbert/messagereuse/
│   ├── MainActivity.kt
│   ├── MoreMenu.kt
│   ├── AiSettingsScreen.kt
│   ├── MessageRepository.kt
│   ├── AiOptimizer.kt
│   ├── AiSupportSettings.kt
│   ├── AiProvider.kt
│   ├── LocalAiProvider.kt
│   ├── GeminiApiProvider.kt
│   └── SecureApiKeyStore.kt
└── src/test/java/at/salbert/messagereuse/
    ├── MessageTest.kt
    ├── AiSupportSettingsTest.kt
    ├── AiProviderRoutingTest.kt
    └── SecureApiKeyStoreTest.kt
```

**Structure Decision**: Keep the existing single-module Android application.
Extract mode state, credential operations, provider routing, and validation
from `MainActivity` into small Kotlin collaborators so they are unit-testable.
Use a Compose More-menu/toolbar path and Settings surface launched from the
existing Activity. Keep the current message persistence repository responsible
only for messages, and retain unmodified message-list/editor Views behind the
Compose entry point.

## Complexity Tracking

No violations to justify.
