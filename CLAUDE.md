# Tide: expense tracker (Android)

Personal Android app that captures payment SMS and UPI-app notifications, asks for a one-tap category, and learns habits. All data stays on the phone. No server. Package `com.tide`, single module `app`.

## Read these first
- `docs/HANDOFF.md`: current status, setup on a new laptop, what to do next
- `docs/DECISIONS.md`: every big decision and why. **Add an entry whenever a big decision is made or changed.**
- `docs/ARCHITECTURE.md`: structure, data model, capture pipeline, "as built" code map. Update when structure changes.
- `docs/DESIGN.md`: design system and rules. Update when design changes.
- `docs/BUILD_CONTRACTS.md`: exact class names and signatures shared between parts. Update when a shared signature changes.
- `docs/TEST_CHECKLIST.md`: how to test on a phone
- `docs/BUILD_PLAN.md`: approved phased plan
- `design/tide-app.html` (source in `design/src/`): the visual and copy reference. Port layouts, copy and states 1:1.

## Stack
Native Kotlin and Jetpack Compose (Material 3), Room, DataStore, WorkManager, Hilt, Navigation Compose, Glance widgets, BiometricPrompt. Gradle 9.9.2, AGP 9.5.2 (built-in Kotlin, no kotlin-android plugin), Kotlin 2.4.21. compileSdk 37.1, targetSdk 36, minSdk 26. Versions are in `gradle/libs.versions.toml`.

## Commands (repo root, PowerShell)
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```
Needs a JDK 17 or newer, Android SDK platform 37.1 and a `local.properties` with `sdk.dir` (Android Studio creates it; it is git-ignored). Debug APK: `app\build\outputs\apk\debug\app-debug.apk`.

## Rules
- Money is stored as integer paise, never floats.
- Never log or store raw SMS bodies by default. OTP text is never stored.
- Real bank messages used for tests stay in `app/src/test/resources/private/` (git-ignored). Only redacted fixtures may be committed.
- Duplicate prevention is a hard requirement: pair one SMS with one notification per transaction (ref number, else same amount within 10 minutes). See `docs/ARCHITECTURE.md`.
- Accessibility: 48dp touch targets, contrast 4.5:1, TalkBack labels, respect reduced motion, 13sp minimum text.
- Sentence-case copy, plain words, no emoji.
- Do not commit `local.properties`, signing keys, build output or real messages.
- Git identity for this repo must be the personal GitHub identity, never a work name or email (D-25).
- Keep the docs in sync with the work: a change that affects a decision, the structure, a shared signature or the design updates the matching file in the same session. Update "Build status" in HANDOFF.md after each build.

## State in one line
Code written; debug and release APKs build; 138 unit tests pass; first device testing done on a Motorola Edge 50 Neo, with more checks listed in HANDOFF.md.
