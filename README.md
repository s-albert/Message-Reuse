# Message reuse

Native Android application written in Kotlin. Open this repository root in Android Studio.

The [React PWA](web/README.md) supports local message management and sharing on
Android and iOS. AI remains available only in the Android app.

## Build and test

Use JDK 21 and Android SDK 36. Set JAVA_HOME to your JDK and ANDROID_HOME to
your SDK (or set sdk.dir in an untracked local.properties file).

    ./gradlew assembleDebug testDebugUnitTest lintDebug

On Windows use gradlew.bat. The debug APK is app/build/outputs/apk/debug/app-debug.apk.
The project uses Android Gradle Plugin 9.5.2, Gradle 9.6.0, Kotlin 2.3.0,
and Jetpack Compose BOM 2025.10.01. Android API 26 and newer are supported.

## Features

- Create/edit message templates, optional titles, required message text.
- Save, undo, and confirm discarding edits; drafts survive activity recreation.
- Swipe right to share; swipe left or tap a message for share/edit/delete actions.
- More > Reorder enables long-press dragging; More > Done reordering exits.
- More > Settings controls AI support. No AI support is the default; users can
  choose an available local model or configure an API key for the online
  provider.
- All #DATE and #TIME placeholders expand at sharing time using the device locale.
- #GEO requests a current location only when sharing and inserts a Maps link.
- Plain text and links share through Android's share sheet.
- Light/dark appearance follows the device; feedback opens an email draft.
- More > Export messages saves a JSON backup for import into the web app.

AI settings do not send message content when No AI support is selected. API
keys are masked in the UI and stored through Android Keystore-backed
protection. Local model availability is device-dependent; selecting Local
model never silently falls back to the online provider. Online AI requires
network access and may be subject to provider quotas and rate limits.

## Updating an existing installation

The application ID remains at.salbert.MessageReuse, versionCode is increased from
200102 to 200103, and versionName is 3.0.0. The existing NativeScript prefs.db
SharedPreferences file and messages JSON schema are used directly. Empty lists
remain empty. Unreadable data is not overwritten; startup displays an error.

An in-place update MUST be signed with the same certificate as the installed app.
Use Android Studio's Generate Signed Bundle / APK with your existing keystore.
No signing passwords are embedded in the new build. A debug APK cannot replace
a release installation with a different signature. Do not uninstall the old app
to work around a signature mismatch: that removes its saved messages.

## Migration reference

The former NativeScript/Angular sources, Android/iOS resources, and migration
backup have been removed. Their history remains available in Git. Node.js and
npm are required for the new web app, but not for Android builds. The Kotlin app targets Android;
the former iOS app has not been migrated. Compatibility with existing message
data and the original signing certificate is still required for in-place updates.

## Device acceptance checks

1. Install a release-signed update over the previous app without uninstalling;
   confirm titles, multiline text, and message ordering survive.
2. Add a message; save twice and confirm no duplicate; edit, undo, and discard.
3. Rotate during an edit and check draft preservation; test the system back gesture.
4. Delete all messages and restart; the list should stay empty.
5. Drag a message across several positions, restart, and check the order.
6. Share repeated #DATE/#TIME tokens and a URL; verify the receiving app.
7. Check dark mode, large fonts, keyboard visibility, and feedback with/without
   an email app.

The automated build, unit tests, and lint checks pass. Manual device acceptance
checks require an Android device or emulator and were not run in this
environment.
