# Message reuse

Native Android application written in Kotlin. Open this repository root in Android Studio.

## Build and test

Use JDK 17 and Android SDK 36. Set JAVA_HOME to your JDK and ANDROID_HOME to
your SDK (or set sdk.dir in an untracked local.properties file).

    ./gradlew assembleDebug testDebugUnitTest lintDebug

On Windows use gradlew.bat. The debug APK is app/build/outputs/apk/debug/app-debug.apk.
The project uses Android Gradle Plugin 8.13.2, Gradle 8.13, and Kotlin 2.2.20.
Android 5.0 (API 21) and newer are supported.

## Features

- Create/edit message templates, optional titles, required message text.
- Save, undo, and confirm discarding edits; drafts survive activity recreation.
- Swipe right to share; swipe left or tap a message for share/edit/delete actions.
- More > Reorder enables long-press dragging; More > Done reordering exits.
- All #DATE and #TIME placeholders expand at sharing time using the device locale.
- Plain text and links share through Android's share sheet.
- Light/dark appearance follows the device; feedback opens an email draft.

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

The former NativeScript/Angular sources and Android/iOS resources are archived
in legacy/nativescript and are not included in the Gradle build. Node.js,
NativeScript, and npm are no longer required. Existing generated node_modules,
platforms, hooks, and .migration_backup directories are ignored and left untouched.
The Kotlin app targets Android; the archived iOS app has not been migrated.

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
