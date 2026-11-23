# Quickstart: Configurable AI Support

## Prerequisites

- Windows or macOS/Linux development host with JDK 21.
- Android SDK 36 and an Android API 26+ device or emulator.
- A device that can report local Gemini Nano availability for local-mode tests.
- For API-key tests, a disposable valid Gemini-compatible test key and a
  network-enabled test device. Never commit or log the key.

## Automated validation

From the repository root:

```text
gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Expected result: the unit tests, lint, and debug build complete successfully.
The tests must cover mode persistence, default `NONE`, API-key validation and
removal, provider routing, no-request behavior, local availability failures,
and sanitized provider errors. Include synthetic legacy and authorization keys
(including a key longer than the old 256-character limit), cleanup of quoted
input, persistence of the cleaned value, masking, and unsafe-header rejection.
Synthetic acceptance tests do not prove live provider authentication.

## Secure storage device regression

On a connected, responsive Android device/emulator, run from PowerShell:

```text
.\gradlew.bat :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=at.salbert.messagereuse.SecureApiKeyStoreDeviceTest'
```

`SecureApiKeyStoreDeviceTest` uses synthetic credentials and test-package
preferences to exercise real Keystore encryption, reading through a new store
instance, replacement, and removal without overwriting the user's credential.
The runner is `androidx.test.runner.AndroidJUnitRunner`. Host unit tests alone
cannot verify Android Keystore IV policy.

Validation status (2026-11-23): `:app:testDebugUnitTest` and
`:app:assembleDebugAndroidTest` succeeded. The connected test attempt was
stopped after offline/unresponsive emulator connectivity prevented completion;
the device regression and live provider authentication remain unverified.

## Model discovery regression

`GeminiModelDiscoveryTest` covers stable text-model selection, exclusion of
unsupported/media/preview/Pro models, pagination, and generation against the
returned model using a local HTTP test server with synthetic credentials.
`:app:testDebugUnitTest :app:assembleDebug` passed with all 27 unit tests after
model discovery was added. The subsequent progress-bar change passed
`:app:assembleDebug`; live provider access and progress-bar device checks
remain unverified.

## Manual validation scenarios

1. Launch the application with no saved AI settings. Open More and confirm
   Settings appears immediately after Reorder messages. Confirm the selected
   mode is No AI support.
2. Select Local model. Confirm availability is shown without blocking the
   settings screen. On an available device, optimize a message and confirm the
   request uses local AI. On an unavailable device, confirm no online fallback.
3. Select API key. Test disposable standard and authorization keys where
   available. Save with surrounding quotes/whitespace and confirm the cleaned
   value is stored and only a masked value is shown. Saving must make no
   network request. Optimize a message and confirm the online adapter is used.
4. Enter empty, whitespace-only, embedded-whitespace, non-printable/non-ASCII,
   and over-4096-character values. Confirm rejection before saving. Save a
   printable synthetic credential and confirm no prefix-based rejection;
   invoke AI and confirm provider rejection produces a sanitized failure while
   preserving the saved mode. Confirm no key appears in UI errors or logs.
5. Switch from API key to No AI support. Confirm the key is removed, then
   invoke the AI action and confirm no request occurs.
6. Start optimization with a deliberately slow response. Confirm the horizontal
   progress bar above the editor remains visible during discovery/generation,
   and AI, undo, redo, and save are disabled. Check both success and failure:
   the bar disappears and applicable controls become enabled again. Confirm
   the indicator has the accessible description `Optimizing message with AI`.
7. Test an empty eligible-model list, HTTP 401/403, 404, 429, 5xx, a transport
   failure, and malformed response JSON. Confirm distinct safe failure categories,
   no provider fallback, no leaked credentials, and cleanup of the progress bar.
8. Restart the app and recreate the Activity during settings and AI operations.
   Confirm the mode persists, message data is unchanged, and the UI remains
   usable with dark mode, large text, and system back navigation.

See [data-model.md](./data-model.md) for states and
[contracts/ai-support.md](./contracts/ai-support.md) for routing behavior.
