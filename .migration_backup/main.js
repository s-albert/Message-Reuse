"use strict";
Object.defineProperty(exports, "__esModule", { value: true });
// this import should be first in order to load some required settings (like globals and reflect-metadata)
var platform_1 = require("nativescript-angular/platform");
var app_module_1 = require("./app.module");
// import { on as applicationOn, launchEvent, suspendEvent, resumeEvent, exitEvent, lowMemoryEvent, uncaughtErrorEvent, ApplicationEventData, start as applicationStart } from "application";
// applicationOn(lowMemoryEvent, function (args: ApplicationEventData) {
//     if (args.android) {
//         // For Android applications, args.android is an android activity class.
//         console.log("Activity: " + args.android);
//     } else if (args.ios) {
//         // For iOS applications, args.ios is UIApplication.
//         console.log("UIApplication: " + args.ios);
//     }
// });
// applicationOn(uncaughtErrorEvent, function (args: ApplicationEventData) {
//     if (args.android) {
//         // For Android applications, args.android is an NativeScriptError.
//         console.log("NativeScriptError: " + args.android);
//     } else if (args.ios) {
//         // For iOS applications, args.ios is NativeScriptError.
//         console.log("NativeScriptError: " + args.ios);
//     }
// });
// A traditional NativeScript application starts by initializing global objects, setting up global CSS rules, creating, and navigating to the main page. 
// Angular applications need to take care of their own initialization: modules, components, directives, routes, DI providers. 
// A NativeScript Angular app needs to make both paradigms work together, so we provide a wrapper platform object, platformNativeScriptDynamic, 
// that sets up a NativeScript application and can bootstrap the Angular framework.
platform_1.platformNativeScriptDynamic().bootstrapModule(app_module_1.AppModule);
