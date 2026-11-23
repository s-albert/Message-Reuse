# Research: Configurable AI Support

## Decision: Use a provider boundary with explicit mode routing

**Rationale**: The current application calls Gemini Nano directly from
`MainActivity`, which makes the AI action unable to distinguish disabled,
unavailable, missing-key, and ready states. A small provider boundary lets the
existing local implementation and the API-key implementation share one
sanitized result/error contract while guaranteeing that the selected mode is
the only mode invoked.

**Alternatives considered**:

- Keep all routing in `MainActivity`: rejected because it is difficult to unit
  test and encourages UI callbacks to own security-sensitive behavior.
- Automatically fall back from local to online AI: rejected by FR-005 and the
  privacy-first default.

## Decision: Keep Gemini Nano as the local provider

**Rationale**: The repository already uses ML Kit GenAI Prompt,
`Generation.getClient()`, and `FeatureStatus` to detect and call Gemini Nano.
Reusing that path preserves current behavior and avoids introducing a second
local-model integration.

**Alternatives considered**:

- Replace the existing local integration: rejected because it expands scope and
  risks changing current AI output behavior.
- Treat local availability as a static setting: rejected because device
  capability can change and the current check is asynchronous.

## Decision: Use a Gemini-compatible API-key adapter behind the provider boundary

**Rationale**: No online provider or HTTP client exists in the repository, while
the feature requires API-key mode to be an actionable provider choice. The
existing Google Gemini local integration is the least surprising provider
family for the initial adapter. The provider-specific request details remain
behind the boundary, allowing later provider changes without changing settings
or credential behavior.

**Alternatives considered**:

- Add a provider catalog: rejected because the specification explicitly places
  provider selection out of scope.
- Store an API key without an online adapter: rejected because API-key mode
  would appear configured but could not fulfill the existing AI action.
- Hard-code a provider throughout the UI: rejected because it couples
  credentials, request formatting, and user settings.

## Decision: Use Android Keystore-backed credential protection

**Rationale**: The API key is a secret and must not be stored in ordinary
preferences or logs. Keystore-backed encryption provides protection tied to the
device while allowing the non-secret selected mode to remain in `prefs.db`.
Switching to No AI support deletes the encrypted credential.

**Alternatives considered**:

- Plain `SharedPreferences`: rejected because it violates the constitution's
  security-first rule and FR-007.
- Logging or returning provider exception text: rejected because keys and
  request details can leak through localized exception messages.

## Decision: Use Compose for the modified More-menu path and Settings surface

**Rationale**: The constitution requires new or modified UI to use Jetpack
Compose. The More-menu toolbar path is modified by this feature, so both its
menu entry point and the Settings screen will be Compose surfaces with explicit
state for mode, local availability, key entry, validation, and save behavior.
Unmodified message-list and editor Views remain a compatibility boundary.

**Alternatives considered**:

- Keep the More menu as a programmatic `PopupMenu`: rejected because the
  constitution governs modified UI, not only newly created screens.
- Add more programmatic Views and dialogs: rejected because it would expand the
  existing non-Compose UI pattern contrary to the project constitution.

## Decision: Default missing preferences to No AI support

**Rationale**: This is the recorded clarification and prevents message content
from being sent or AI credentials from being used unexpectedly after upgrade.

**Alternatives considered**:

- Default to Local model: rejected because availability is device-dependent.
- Default to API-key mode: rejected because no credential may exist and it
  could imply network use without an explicit choice.
