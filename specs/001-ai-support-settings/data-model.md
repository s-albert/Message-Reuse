# Data Model: Configurable AI Support

## AI Support Preference

Represents the selected AI behavior for the current app installation.

| Field | Type | Rules |
|---|---|---|
| mode | enum | Exactly `LOCAL`, `API_KEY`, or `NONE`; missing value resolves to `NONE` |
| localAvailability | enum | `AVAILABLE`, `UNAVAILABLE`, or `UNKNOWN`; runtime status only, not a user preference |
| hasApiKey | boolean | Derived state; true only when a protected credential exists |

### State transitions

```text
missing -> NONE
NONE -> LOCAL | API_KEY
LOCAL -> NONE | API_KEY
API_KEY -> NONE | LOCAL
```

Selecting `NONE` deletes the stored API credential. Selecting `API_KEY` without
a locally accepted credential leaves the mode unconfigured and blocks provider
requests until the user saves a key that passes FR-008 input checks. A local availability change updates status
but never changes the selected mode or triggers fallback.

## API Credential

Represents the single sensitive online-provider credential for the installation.

| Field | Type | Rules |
|---|---|---|
| secret | protected string | Stored only through Keystore-backed encryption |
| validationState | enum | `EMPTY`, `INVALID`, `VALID`, or `REMOVED`; `VALID` means locally accepted input, not provider-authenticated |
| maskedValue | derived string | Never contains the complete secret |

Input is cleaned and checked according to FR-008: remove BOM/zero-width space,
trim, remove matching surrounding quotes, and trim again; require 1–4096
printable ASCII characters with no remaining whitespace. The secret is opaque,
with no prefix or fixed-length requirement; both standard and authorization
keys are accepted. Saving performs no remote validation. Gemini determines
credential validity during an explicit AI request; rejection produces a safe
provider failure and preserves the saved mode. Replacing or removing a
credential prevents the app from using the previous value for future requests.

### Encryption payload

The credential uses `AES/GCM/NoPadding` with an Android Keystore-backed key
and randomized encryption enabled. Initialize encryption without caller-supplied
GCM parameters; obtain the generated IV from `Cipher.iv`. Store Base64 of the
12-byte IV followed by ciphertext and the 128-bit authentication tag. Decryption
uses the stored IV with `GCMParameterSpec(128, iv)`. Keep this payload layout
compatible across writes and reads. Encryption or persistence failure must
produce a sanitized save error without falling back to plaintext storage.

## AI Request

Represents the existing message optimization action routed through the selected
provider.

| Field | Type | Rules |
|---|---|---|
| sourceText | string | Must be non-blank before a request starts |
| selectedMode | AI Support Preference.mode | Determines the only permitted provider |
| result | sanitized string | Must preserve the existing optimizer sanitization contract |
| outcome | enum | `READY`, `DISABLED`, `UNAVAILABLE`, `MISSING_CREDENTIAL`, or `FAILED` |

No request is created or transmitted when the selected mode is `NONE`.
Provider failures preserve the saved preference and produce a user-safe error.
