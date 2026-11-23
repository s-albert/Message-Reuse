# AI Support UI and Provider Contract

## Settings entry point

- The Compose More-menu toolbar path contains `Settings` immediately after
  `Reorder messages`.
- Opening Settings does not start an AI request.
- Settings exposes exactly `Local model`, `API key`, and `No AI support`.
- The current mode is visibly selected.
- Local model availability is displayed as status, not as an implicit mode
  change. The Local model radio button and label control are disabled while
  checking and for `UNKNOWN` or `UNAVAILABLE`; they are enabled only for
  confirmed `AVAILABLE`. A previously saved Local model selection remains
  visible without silently changing the mode.

## Mode behavior

| Selected mode | Ready condition | AI action behavior |
|---|---|---|
| Local model | Local model status is `AVAILABLE` | Send only to the local provider |
| Local model | Local model status is not `AVAILABLE` | Do not send; show actionable unavailable guidance |
| API key | Protected credential passed local input checks | Send only to the online adapter; Gemini determines authentication |
| API key | Credential is absent | Do not send; request a key |
| No AI support | Always | Do not create a request or access a credential |

The implementation MUST NOT silently switch rows in this table.

## Credential input contract

- Apply FR-008 cleaning and safety checks before saving; accept opaque standard
  and authorization keys without a required prefix or fixed length.
- Saving and opening Settings make no authentication request. A saved key is
  not proof of provider authentication.
- Send the credential in the `x-goog-api-key` header when the user invokes AI.
- Provider rejection yields a sanitized failure, preserves the mode, and never
  causes fallback or exposes the credential.

## Optimization progress

- Display an indeterminate horizontal progress bar above the editor inputs
  while `isAiOptimizing` is true, including online discovery and generation.
- Give the indicator the accessible description `Optimizing message with AI`.
- Hide the indicator when idle and after success or failure using the existing
  request cleanup path. Replace the short-lived start toast with this indicator.
- Disable AI, undo, redo, and save actions for the duration of processing.

## Online model discovery and failures

- On each online optimization, call `GET /v1beta/models` with `x-goog-api-key`,
  follow `nextPageToken`, and reject repeated pagination tokens safely.
- Select only advertised resources matching stable Gemini Flash or Flash-Lite
  names (optionally a numeric release suffix), with `generateContent` support.
  Prefer Flash-Lite, then higher major/minor versions; exclude media, preview,
  and Pro variants. Use the selected resource in the generation URL.
- Discovery failure or no eligible model prevents generation; discovery alone
  does not establish permission or quota for generation. No local/provider
  fallback or saved-mode change occurs.
- Map 401/403 to `AUTHORIZATION`, 404/no eligible model to `MODEL_UNAVAILABLE`,
  429 to `RATE_LIMIT`, 5xx to `SERVICE_UNAVAILABLE`, transport I/O failures to
  `NETWORK`, and malformed response JSON/other HTTP failures to `PROVIDER`.
  Keep raw server responses and exception details out of user-visible errors.

## Provider boundary

The AI action consumes a provider-independent operation:

```text
optimize(sourceText) -> Success(sanitizedText) | Failure(userSafeReason)
```

The router selects exactly one implementation from the saved mode. The local
implementation wraps the current Gemini Nano calls. The API-key implementation
uses the Gemini-compatible online adapter and reads the credential only for the
duration of the request. Provider exceptions are mapped to user-safe reasons;
raw exception text and credentials are never returned to the UI.

## Persistence contract

- Mode is persisted in the existing private preferences file under a
  feature-specific key.
- The protected credential is stored separately through the Keystore-backed
  credential store using AES-GCM. Keystore generates a fresh IV for each
  encryption; caller-provided encryption IVs are prohibited. Preserve the
  IV-plus-authenticated-ciphertext payload described in `data-model.md`.
- A save failure returns a sanitized error and must never fall back to plaintext
  storage or claim the credential was saved.
- Missing mode resolves to `NONE`.
- Switching to `NONE` removes the credential.
- Corrupt or unreadable AI settings fail closed to `NONE` and preserve existing
  message data.
