# A-TO-Z PROJECT WORKFLOW & BLUEPRINT
**Directive for AI:** Execute this workflow sequentially. Do not jump ahead. Check off tasks internally and update `working.md` after every step.

## PHASE 1: The Base Shield & Immortality (Foundation)
**Goal:** Create a shell that the Android OS cannot kill to ensure 24/7 protection.
1. **Initialize Project:** Setup Kotlin Android project. Target SDK 34, Min SDK 24.
2. **Dependencies:** Add Coroutines, Room, CameraX, Firebase, ML Kit, Location Services.
3. **Permission Manager:** Create a robust utility to request and check all dangerous permissions, especially the transition from Foreground to Background Location, and routing the user to system settings for Accessibility & Battery Optimization bypass.
4. **SafetyForegroundService:** Build the core service. Implement the persistent notification ("Shield Active"). Tie all future listeners (Shake, Audio) to this service's lifecycle.

## PHASE 2: Physical & Sensor Triggers
**Goal:** Implement non-visual hardware triggers.
1. **Shake Detection:** Implement `SensorManager`. Use accelerometer data with a high-pass filter to distinguish between running/jogging and violent shaking/struggling.
2. **Altitude Drop:** Combine Barometer and Accelerometer. Detect a rapid decrease in altitude coupled with momentary zero-G to detect a fall or drop.
3. **Hardware Sequence (Volume):** Create `HardwareTriggerService` extending `AccessibilityService`. Intercept `KeyEvent.KEYCODE_VOLUME_UP` and `DOWN`. Map a custom sequence (e.g., Up-Down-Up) to trigger the SOS Dispatcher.
4. **Power Button 4x:** Implement a `BroadcastReceiver` listening for `Intent.ACTION_SCREEN_ON` and `Intent.ACTION_SCREEN_OFF`. Count instances within a 3-second window.

## PHASE 3: Screen & UI Triggers
**Goal:** Stealth and anticipatory actions.
1. **Black Screen "SOS":** Request `SYSTEM_ALERT_WINDOW`. Create a fully black, translucent overlay over the screen. Listen to `MotionEvent` and implement gesture recognition for tracing "S-O-S" with a finger.
2. **Hold-to-Stay-Safe:** Build a UI fragment with a large thumbprint button. On `ACTION_DOWN`, stay idle. On `ACTION_UP`, start a 5-second `CountDownTimer`. If biometric/PIN is not entered before 0, trigger SOS.
3. **Duress PIN:** In the main login/unlock screen, if the correct PIN is entered, open app settings. If the Duress PIN is entered, open a fake UI (like a calculator) while silently invoking the SOS Dispatcher in the background.

## PHASE 4: SOS Execution (Comms & Evidence)
**Goal:** What the app does the millisecond an SOS is triggered.
1. **Native SMS Dispatcher:** Use `SmsManager`. Automatically pull the device's precise location (`FusedLocationProviderClient`) and battery percentage. Send SMS directly using the native SIM to saved contacts.
2. **Silent Recording:** Implement CameraX. Bind it to the `SafetyForegroundService` (no UI preview). Silently record 30-second clips of audio and video (front and back cameras sequentially) and save to `Context.getFilesDir()`.
3. **Live Cloud Tracking:** Push latitude/longitude to Firebase Realtime Database every 5 seconds.
4. **Route Monitoring:** Allow user to set a destination. Calculate expected route bounds. Trigger a silent warning if the user deviates from the bounds for > 2 minutes.

## PHASE 5: Edge AI & Audio Triggers
**Goal:** Autonomous environmental awareness.
1. **Voice Trigger:** Integrate local TFLite or ML Kit model. Maintain a rolling 2-second audio buffer (do not save to disk). Listen for the specific safe word/phrase.
2. **Danger Audio:** Use an audio classification model (TFLite) to detect high-pitch screams or breaking glass.

## PHASE 6: The Offline Mesh Network
**Goal:** Survival in dead zones or isolated areas.
1. **Low-Bandwidth SMS:** Create a compression utility. Compress coordinates and emergency state into a Base64 string that fits into a single SMS packet for extremely weak 2G signals.
2. **BLE Mesh Broadcaster:** If no cell signal is detected, switch to Bluetooth Low Energy (BLE) Advertising. Broadcast a secure SOS payload containing location.
3. **Nearby Guardian Detection:** Program the app to continuously scan for BLE SOS beacons. If App User B picks up App User A's beacon, User B's app uses its internet connection to silently upload User A's location to the Firebase database.
