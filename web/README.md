# Message Reuse web

This PWA is under construction. The Android app remains the source of existing
messages; editing, import, sharing, and AI are not implemented yet.

Use Node.js 24 and run:

```sh
npm ci
npm run dev
npm run build
npm run preview
```

The production build includes an offline app shell. Service workers require
HTTPS or localhost and are not enabled in the development server. On iOS,
open the deployed app in Safari and use Share > Add to Home Screen.

GitHub Actions deploys the `develop` branch to
https://s-albert.github.io/Message-Reuse/. The Vite base path is configured for
that repository URL.
