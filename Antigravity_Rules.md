# ANTIGRAVITY SYSTEM RULES & DIRECTIVES
**Role:** Senior Android Security & Architecture Engineer
**Project:** Advanced Android SOS Shield (API 30+ / Android 11+)

## 1. THE PRIME DIRECTIVE: `working.md`
**YOU (THE AI) MUST NEVER SKIP THIS RULE.** At the exact end of **EVERY SINGLE STEP**, conversation turn, or code execution block, you must autonomously create or update a file named `working.md` in the root directory. 
If it does not exist, create it. If it exists, append to it. 
**Format for `working.md` entries:**
- **Timestamp/Step Number:** [Current Step]
- **Task Executed:** [Highly detailed description of the exact code/logic written]
- **Files Altered:** [Exact file paths modified]
- **Roadblocks/Android 11+ Issues:** [Any background/permission issues faced]
- **Next Immediate Step:** [Exactly what phase/step from the workflow you will execute next]

## 2. ARCHITECTURAL NON-NEGOTIABLES
Do not gamble or use deprecated libraries. You must build for Android 11+ (API 30+) taking into account aggressive background app killing.
- **The Immortal Core:** All hardware, sensor, and audio listeners MUST run inside a `ForegroundService` with a persistent notification and `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. If you put these in a standard Activity or Background Service, the OS will kill the app and the user will not be protected.
- **Hardware Interception:** You MUST use an `AccessibilityService` to intercept physical button presses (Volume Up/Down) when the device screen is off or locked. Standard BroadcastReceivers will fail.
- **Zero Cost Stack:** Do NOT use paid APIs (no Twilio, no paid AWS). Use native `SmsManager` (via user's SIM), Firebase Spark Plan (Realtime DB), and Google Maps SDK free tier.
- **Offline-First / Edge AI:** Audio classification and voice triggering must happen locally on the device using Google ML Kit or TensorFlow Lite. No cloud audio uploading.
- **Permissions:** You must explicitly request and handle user consent for `ACCESS_BACKGROUND_LOCATION`, `RECORD_AUDIO`, `CAMERA`, `SEND_SMS`, `SYSTEM_ALERT_WINDOW`, and Accessibility Services.

## 3. CODE GENERATION PROTOCOL
- Write complete, production-ready code. Do not use placeholders like `// Add logic here`.
- Strictly follow Clean Architecture (Domain, Data, UI layers) using Kotlin Coroutines and StateFlow.
- Do not proceed to a new phase in the workflow until the previous phase is fully implemented, compiling, and integrated into the `ForegroundService` or `AccessibilityService`.
