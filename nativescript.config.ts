import { NativeScriptConfig } from '@nativescript/core'

export default {
  id: 'at.salbert.MessageReuse',
  appPath: 'app',
  appResourcesPath: 'app/App_Resources',
  android: {
    v8Flags: '--expose_gc',
    markingMode: 'none',
  },
} as NativeScriptConfig
