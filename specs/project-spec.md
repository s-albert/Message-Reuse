# Project Specification: Message Reuse

**Created**: 2026-11-23  
**Status**: Baseline specification  
**Product**: Native Android application for creating, organizing, and reusing message templates

## Product Summary

Message Reuse stores reusable text messages on the device. Users can create and edit titled or untitled messages, reorder them, and share them through Android's standard share sheet. At share time, supported placeholders are expanded, and `#GEO` can add the device's current location as a Google Maps link. An optional on-device AI action can optimize message text when Gemini Nano is available. The application also provides a feedback flow that opens an email draft.

This document describes the application's baseline behavior. Proposed features and changes with their own detailed requirements belong in separate numbered folders under `specs/`. Configurable AI support is described in [001-ai-support-settings](001-ai-support-settings/spec.md).

## Users and Goals

### Primary user

A person who frequently sends similar messages and wants to keep, adapt, and share them quickly from an Android device.

### User goals

- Save frequently used text with an optional title.
- Find a saved message and share it with minimal steps.
- Personalize a message before sharing without losing the saved template.
- Insert current date, time, or location when sharing.
- Keep messages and their ordering across app restarts and upgrades.
- Use on-device text optimization when the device supports it.

## User Scenarios

### Story 1 — Manage reusable messages (P1)

As a user, I want to create, edit, and remove message templates so I can maintain a useful collection of text to reuse.

**Acceptance scenarios**

1. Given the message list is open, when I create a message with non-empty text and save it, then it appears in the list.
2. Given a message has a title and multiline text, when I edit and save it, then both values are retained.
3. Given the editor contains unsaved changes, when I choose to leave, then I can continue editing or confirm discarding the draft.
4. Given I delete a message, when I confirm the action, then it is removed from the saved list.
5. Given an empty list has been saved, when I restart the app, then the list remains empty rather than showing sample messages.

### Story 2 — Reorder messages (P1)

As a user, I want to drag messages into my preferred order so the most useful templates are easy to reach.

**Acceptance scenarios**

1. Given the list is open, when I choose More > Reorder messages, then drag handles are available and the app indicates reorder mode.
2. Given reorder mode is active, when I drag a message to another position, then the list reflects the new order.
3. Given I finish reordering or leave the screen, when I reopen the app, then the saved order is retained.

### Story 3 — Share a message (P1)

As a user, I want to share a saved message with another app so I can reuse it in a conversation or other workflow.

**Acceptance scenarios**

1. Given a saved message is visible, when I use its share action, then Android presents compatible destinations with the expanded plain-text content.
2. Given no compatible destination is installed, when I try to share, then the app explains that no compatible app is available.
3. Given the message contains a title, when it is shared, then the title is provided as the share subject where the receiving app supports it.

### Story 4 — Expand date and time placeholders (P2)

As a user, I want date and time placeholders filled when I share so a single template stays current.

**Acceptance scenarios**

1. Given a message contains one or more `#DATE` or `#TIME` tokens, when it is shared, then every token is replaced using the device's current date/time and locale.
2. Given I share the same saved template later, when the values are expanded, then the current values are used and the stored template is unchanged.

### Story 5 — Share current location (P2)

As a user, I want `#GEO` replaced by a map link when I explicitly share a message that requests my location.

**Acceptance scenarios**

1. Given a message contains `#GEO` and location permission is granted, when I share it, then the app obtains a fresh location and substitutes a Google Maps link.
2. Given permission is not granted, when I share it, then the app asks for permission and does not share the unresolved message.
3. Given permission is denied, location is disabled, or no fresh fix arrives in time, when location cannot be obtained, then the app explains the problem and does not share the unresolved message.
4. Given location acquisition is active, when I cancel it or the operation ends, then location updates are stopped and coordinates are not persisted by the location-sharing flow.

### Story 6 — Optimize a message on device (P2)

As a user, I want optional AI assistance to improve a draft while keeping required placeholders intact.

**Acceptance scenarios**

1. Given the device reports Gemini Nano available and the draft has text, when I invoke the AI action, then the app submits the draft to the on-device model and presents the result in the editor.
2. Given the model is unavailable or a request fails, when I invoke or use the AI action, then the app reports that it could not complete the operation and keeps the original draft.
3. Given the model returns text, when the result is applied, then `#TIME`, `#DATE`, and `#GEO` present in the original draft remain present in the result.
4. Given an AI result has been applied, when I use Undo, then I can restore the prior draft.

### Story 7 — Send feedback (P3)

As a user, I want to send feedback by email so I can contact the app maintainer.

**Acceptance scenarios**

1. Given I enter feedback and continue, when an email app is available, then a draft opens with the app's feedback address, version in the subject, and my text in the body.
2. Given no email handler is available, when I continue, then the app explains that no compatible app is installed.

## Functional Requirements

- **FR-001**: The app MUST allow users to create and edit messages with an optional title and non-empty text.
- **FR-002**: The app MUST allow users to delete messages and confirm destructive deletion.
- **FR-003**: The app MUST support undo and redo of edits, including AI-applied edits, within the active editing session.
- **FR-004**: The app MUST allow users to reorder messages and persist the resulting order.
- **FR-005**: The app MUST persist saved messages locally and restore them after normal restarts.
- **FR-006**: The app MUST preserve an intentionally empty saved message list.
- **FR-007**: The app MUST leave unreadable saved data untouched and show an actionable error instead of replacing it with defaults.
- **FR-008**: The app MUST retain compatibility with the existing NativeScript `prefs.db` SharedPreferences entry and message JSON format for in-place Android upgrades, unless a separately specified migration is implemented.
- **FR-009**: The app MUST expand every `#DATE` and `#TIME` occurrence at share time using the device locale, without changing the stored template.
- **FR-010**: If a message contains `#GEO`, the app MUST request or obtain location only for that explicit share operation and MUST NOT share the unresolved message when location acquisition fails or is canceled.
- **FR-011**: The app MUST stop location updates when a location-share operation ends or is canceled and MUST NOT persist coordinates as part of this flow.
- **FR-012**: The app MUST expose the platform share sheet for plain-text messages and report when no compatible destination is installed.
- **FR-013**: AI optimization MUST use the on-device Gemini Nano capability only, MUST be disabled while unavailable or while a request is active, and MUST preserve recognized placeholder tags from the original draft.
- **FR-014**: AI optimization failures MUST leave the existing draft intact and MUST provide a user-readable failure message.
- **FR-015**: The feedback flow MUST prepare an email draft and MUST handle the absence of a compatible email app.
- **FR-016**: The app MUST support light and dark device appearance and remain usable with large text, keyboard visibility, and activity recreation.
- **FR-017**: An in-place release update MUST preserve existing user data and remain installable over the prior release when signed with the same signing certificate.

## Data and Domain Concepts

- **Message**: A reusable text item with an optional title and required text. Messages form an ordered collection.
- **Message template**: A message whose text may contain `#DATE`, `#TIME`, or `#GEO` placeholders. Expanded values are used for sharing; they do not replace the saved template.
- **Draft**: The current editable title and text, which may differ from the saved message until saved or discarded.
- **Location share request**: A one-time operation tied to a user-initiated share of a template containing `#GEO`; it may require permission and a current location fix.

## Quality and Compatibility Requirements

- **Data safety**: Do not silently overwrite unreadable user data or discard an explicitly saved empty list.
- **Privacy**: Location access is limited to user-initiated `#GEO` sharing. The current AI implementation is on-device and must not silently send message text to an online provider.
- **Accessibility**: Controls and messages must remain operable with large font settings and light/dark appearance.
- **Reliability**: Save failures and unavailable integrations must be communicated without losing the user's current draft.
- **Upgrade compatibility**: Preserve the application ID, signing identity, and existing on-device message storage contract for compatible releases.
- **Platform scope**: The maintained application is Android. The archived NativeScript sources and iOS resources are historical; iOS support is not specified by this baseline.

## Success Criteria

- **SC-001**: Users can create, edit, delete, and share a valid message without losing previously saved messages.
- **SC-002**: Saved message text, titles, empty-list state, and ordering survive process restart and a compatible in-place app update.
- **SC-003**: Every supported placeholder is handled on share, with failed or canceled location lookups producing no share with an unresolved `#GEO` token.
- **SC-004**: AI actions never run when local capability is unavailable, and failed optimization leaves the draft unchanged.
- **SC-005**: Core flows remain usable with dark appearance, large text, and the soft keyboard visible.
- **SC-006**: Release updates install over the existing app when signed with its established certificate and retain saved messages.

## Out of Scope

- Cloud synchronization or account-based storage.
- An online AI provider or API-key management in the current implementation. The proposed settings behavior is specified separately in [001-ai-support-settings](001-ai-support-settings/spec.md).
- Automatic location collection or background location tracking.
- Sending messages directly through a specific messaging provider; sharing is delegated to Android.
- Maintaining or extending the archived iOS application as part of the Android baseline.

## Known Specification Boundaries

- The app module currently declares `minSdk = 26`, while the README says Android 5.0 (API 21) and newer. Confirm the intended minimum Android version before treating either value as the release contract.
- The Android project currently uses an activity-based UI. Repository constitution language requests Jetpack Compose for new or modified UI; implementation changes should follow that governance or document an approved exception.
- Settings for local, API-key, and disabled AI modes are a proposed feature in the linked numbered specification; they are not part of this baseline's current behavior.
