# Feature Specification: Configurable AI Support

**Feature Branch**: `001-ai-support-settings`

**Created**: 2026-11-23

**Status**: Draft

**Input**: User description: "Insert a settings menu item after Reorder message in the 3 dots menu. In the settings menu the user can select to use a local LLM if available or insert an API key or no AI support"

## Clarifications

### Session 2026-11-23

- Q: What should be the default AI support mode for users with no saved preference? → A: No AI support.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Choose an AI support mode (Priority: P1)

As a user, I want to choose how the application provides AI support so that I
can use an available on-device model, configure an online provider, or disable
AI entirely according to my privacy and availability preferences.

**Why this priority**: The setting is the core user value and must provide a
clear, safe choice before any AI action is used.

**Independent Test**: Open the More menu, open Settings, select each available
AI mode, and verify that the selected mode is shown after leaving and reopening
Settings.

**Acceptance Scenarios**:

1. **Given** the message list is visible, **When** the user opens the More menu,
   **Then** Settings appears immediately after Reorder messages.
2. **Given** Settings has confirmed a local model is available, **When** the
   user selects Local model, **Then** the application saves that choice.
   While checking, unknown, or unavailable, the choice is disabled and its
   availability status remains visible.
3. **Given** Settings is open, **When** the user selects API key and enters a
   valid key, **Then** the application saves the configured mode without
   displaying the complete key.
4. **Given** Settings is open, **When** the user selects No AI support, **Then**
   the application saves the choice and does not request or retain an API key.

---

### User Story 2 - Use AI according to the selected mode (Priority: P2)

As a user, I want the existing AI action to follow my selected support mode so
that it behaves predictably and does not use a provider I did not choose.

**Why this priority**: A preference is only useful if the existing AI action
honors it consistently.

**Independent Test**: Configure each mode, invoke the existing AI action, and
verify that it uses only the configured capability or gives an actionable
message when that capability is unavailable.

**Acceptance Scenarios**:

1. **Given** Local model is selected and available, **When** the user invokes AI
   support, **Then** the request is processed locally.
2. **Given** Local model is selected but unavailable, **When** the user invokes
   AI support, **Then** the application explains that local AI is unavailable
   and does not silently use an online provider.
3. **Given** API key mode is selected with a stored key, **When** the user
   invokes AI support, **Then** the request uses the configured online provider.
4. **Given** No AI support is selected, **When** the user invokes AI support,
   **Then** the application explains that AI support is disabled and does not
   send message content or call an AI provider.
5. **Given** optimization is ready, **When** the user presses the AI button,
   **Then** a progress bar remains visible throughout processing, duplicate AI
   requests are blocked, and the bar disappears after success or failure.
6. **Given** API key mode is ready, **When** optimization begins, **Then** the
   adapter discovers eligible models before generation and reports a safe
   model-unavailable failure if none are found.

---

### User Story 3 - Safely manage the API key (Priority: P3)

As a user, I want to replace or remove my API key so that I can control access
to the online provider.

**Why this priority**: API credentials are sensitive and must be manageable
without exposing them or leaving stale access enabled.

**Independent Test**: Add a key, replace it, remove it, and restart the
application while verifying masked display and the resulting AI behavior.

**Acceptance Scenarios**:

1. **Given** an API key is stored, **When** the user opens Settings, **Then**
   the key is represented in masked form and is never shown in full.
2. **Given** an API key is stored, **When** the user replaces or removes it,
   **Then** the previous key can no longer authorize future AI requests.
3. **Given** no API key is configured, **When** the user selects API key mode,
   **Then** Settings requires a key before online AI support can be used.
4. **Given** a standard or authorization key passes FR-008 input checks,
   **When** the user saves it, **Then** the cleaned key and API key mode are
   saved without a network request or a claim that authentication succeeded.
5. **Given** a saved key is rejected by Gemini, **When** the user invokes AI,
   **Then** the app shows a sanitized provider failure and preserves the saved
   mode without falling back to another provider.

### Edge Cases

- The device reports that local AI is unavailable, becomes unavailable, or
  changes availability while Settings is open.
- The user saves an empty, whitespace-only, unsafe, or excessively long key.
- The user enters a newer authorization key, a legacy standard key, or a key
  copied with surrounding quotes or whitespace; safe cleaned input is saved
  without requiring a known prefix.
- A key passes local input checks but is rejected by Gemini during an AI request.
- The online provider rejects the key, is unreachable, or returns a rate-limit
  or service error.
- The user leaves Settings with unsaved edits or presses back during key entry.
- Existing users have no AI preference saved when the feature is first opened.
- The application is restarted, the device rotates, or the process is recreated
  while the settings screen or a request is active.
- The user switches from API key mode to No AI support and later returns to API
  key mode.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The More menu MUST contain a Settings item immediately after
  Reorder messages.
- **FR-002**: Settings MUST provide exactly three AI support choices: Local
  model, API key, and No AI support.
- **FR-003**: The application MUST persist the selected AI support choice across
  normal restarts and activity recreation.
- **FR-004**: Settings MUST indicate whether the Local model option is currently
  available on the device. Both its radio button and label control MUST be
  disabled while checking, when availability is unknown, or when unavailable;
  selection is enabled only after availability is confirmed. Availability
  changes MUST preserve the saved mode and MUST NOT trigger provider fallback.
- **FR-005**: The application MUST NOT fall back from Local model to an online
  provider without an explicit user choice.
- **FR-006**: API key mode MUST allow the user to enter, replace, and remove an
  API key.
- **FR-007**: API keys MUST be protected using the platform's secure credential
  storage, MUST be masked in the interface, and MUST never be written to logs,
  analytics, crash messages, or user-visible error text.
- **FR-008**: Before saving, the application MUST remove BOM and zero-width
  space characters, trim surrounding whitespace, remove matching surrounding
  single or double quotes, and trim again. It MUST reject empty values, values
  longer than 4096 characters, remaining whitespace, and characters outside
  printable ASCII (U+0021–U+007E), with a clear non-sensitive error. Credentials
  MUST be treated as opaque: no required prefix, fixed length, or legacy-format
  regex may reject standard or authorization keys (including `AIza…` and
  `AQ.…`). Saving MUST NOT make a network request or imply authentication;
  Gemini determines credential validity when the user invokes AI support.
- **FR-009**: Selecting No AI support MUST disable AI requests and MUST remove
  any stored API key.
- **FR-010**: The existing AI action MUST use only the selected support mode.
- **FR-011**: When the selected capability is unavailable or a request fails,
  the application MUST show an actionable, non-sensitive error and preserve
  the user's saved preference.
- **FR-012**: The application MUST default users with no saved preference to No
  AI support and MUST document that default in user-facing guidance.
- **FR-013**: Settings MUST remain usable with large text, light and dark
  appearance, configuration changes, and system back navigation.
- **FR-014**: The feature MUST include unit tests for mode persistence, key
  validation and removal, local availability handling, no-AI behavior, and
  provider selection.

- **FR-015**: During an active AI optimization, the editor MUST display an
  indeterminate horizontal progress bar above its inputs, with an accessible
  description of the operation. It MUST appear when processing begins, remain
  visible through model discovery and generation, and hide on success or
  failure. AI, undo, redo, and save actions MUST remain disabled while processing
  to prevent duplicate requests and conflicting edits. A transient toast alone
  does not satisfy this requirement.
- **FR-016**: For each online optimization, the adapter MUST discover advertised
  models using the saved key, follow pagination, and select only a stable text
  Flash model supporting `generateContent`. Prefer Flash-Lite, then newer
  versions within that preference. Exclude Pro, preview, image, and audio models.
  If no eligible model is advertised, fail safely without sending the prompt or
  changing the selected provider. Discovery does not guarantee generation access.
- **FR-017**: Online failures MUST distinguish HTTP authorization (401/403),
  unavailable model (404 or no eligible advertised model), quota/rate limit
  (429), temporary service failure (5xx), transport failure, and other provider
  failures. Malformed response JSON MUST NOT be reported as a connectivity
  failure; raw response or exception details MUST NOT reach the UI.

### Key Entities

- **AI Support Preference**: The user's selected mode and the availability state
  shown for local support.
- **API Credential**: A sensitive credential used only when API key mode is
  selected; it has masked presentation and secure storage requirements.
- **AI Request**: An existing user action that transforms or assists with
  message content according to the selected support mode.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: At least 95% of usability test participants can find Settings and
  select an AI mode within 30 seconds without assistance.
- **SC-002**: In validation testing, 100% of AI requests use only the selected
  mode, with zero requests sent when No AI support is selected.
- **SC-003**: In validation testing, 100% of API keys are masked in the
  interface and absent from logs, analytics, crash output, and user-visible
  errors.
- **SC-004**: A saved mode remains unchanged after 100 consecutive activity
  recreations and application restarts in test scenarios.
- **SC-005**: At least 90% of users can recover from an unavailable local model,
  invalid key, or provider failure using the displayed guidance without
  contacting support.

## Assumptions

- The existing AI action remains the entry point for AI-assisted message
  behavior; this feature changes its provider selection rather than adding a
  separate AI workflow.
- API key mode refers to the online AI provider already used or selected by the
  application; choosing a provider catalog is out of scope for this feature.
- Existing users with no saved preference default to No AI support so that
  message content is not sent unexpectedly.
- Local model availability is determined by the device capability exposed to
  the application and may change over time.
- Network access, provider billing, quotas, and provider-specific key formats
  remain external dependencies and are represented through user-safe errors.
- AI-generated content is not persisted as a new data type by this feature.
