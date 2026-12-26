# Message Reuse web

The PWA manages message templates locally, including editing, reordering,
import/export, sharing, and date, time, and location placeholders. AI support
is not available in the web app.

## Move messages from Android

1. In the updated Android app, choose **More > Export messages** and save the
   JSON file. Updating an existing installation requires the same signing key.
2. Open the PWA, choose **More > Import messages**, select the file, and confirm
   replacement. Import replaces the complete list; export a web backup first
   if needed. The Android app's data is not changed.
3. Use **More > Export messages** for backups. The JSON array preserves titles,
   text and order. Invalid imports leave the existing list untouched.

Messages are stored in this browser's IndexedDB, not synced. Browser data can
be cleared or evicted, and an installed app may have separate storage from a
browser tab, especially on iOS. Export backups regularly. Unsaved drafts are
kept in session storage when available; storage errors are shown.

Sharing uses the system share sheet where supported, with a copy fallback.
Sharing `#GEO` requires a fresh location and explicit permission; location is
not stored. The final Share or Copy action requires a separate tap. Feedback
uses an email link; a configured email handler is required.

## Development

Use Node.js 24 and run:

```sh
npm ci
npm run dev
npm test
npm run build
npm run preview
```

The production build includes an offline app shell. Service workers require
HTTPS or localhost and are not enabled in the development server. On iOS,
open the deployed app in Safari and use Share > Add to Home Screen.
Updates activate in the background without reloading open pages; reload to use
the new version. If an older installation remains on the original placeholder,
close all Message Reuse tabs and installed app windows, then reopen it. Do not
clear site data: that also deletes locally stored messages.

GitHub Actions deploys the `develop` branch to
https://s-albert.github.io/Message-Reuse/. The Vite base path is configured for
that repository URL.
