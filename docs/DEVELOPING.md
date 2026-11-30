# Developing Tide

This page is for people who build, test or change the app. If you only want to use Tide, read the [README](../README.md).

## Contents
1. [Build and run (Windows)](#build-and-run-windows)
2. [Debug and release APKs](#debug-and-release-apks)
3. [Low-memory PCs](#low-memory-pcs)
4. [Testing](#testing)
5. [Google sign-in setup](#google-sign-in-setup)
6. [How the account works](#how-the-account-works)
7. [Permissions](#permissions)
8. [Project structure](#project-structure)
9. [Docs index](#docs-index)
10. [Status](#status)
11. [Known limits](#known-limits)
12. [Troubleshooting](#troubleshooting)

## Build and run (Windows)
**Requirements:** a JDK 17 or newer (21 is verified), Android SDK **platform 37.1**, build-tools and platform-tools (Android Studio's SDK Manager installs them), and Git. The app targets API 36 with `minSdk` 26 (Android 8).

1. Clone the repository and open the folder.
2. Create `local.properties` in the repo root (Android Studio writes it for you). Use **forward slashes**; a backslash in this file gets read as an escape and breaks the SDK path:
   ```properties
   sdk.dir=C:/Users/YOU/AppData/Local/Android/Sdk
   # Optional, only for Google sign-in (see docs/GOOGLE_SIGNIN.md):
   googleWebClientId=YOUR_WEB_CLIENT_ID.apps.googleusercontent.com
   ```
   This file is git-ignored. Never commit it.
3. Build and run the unit tests from the repo root in PowerShell:
   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```
   The first build downloads about 1 GB of libraries.
4. Turn on USB debugging on the phone (tap Build number 7 times in About phone, then Developer options, USB debugging), plug it in and accept the prompt.
5. Install with Android Studio's Run button, or:
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
6. Open Tide. You see the Welcome screen (sign in, create an account, or skip), then onboarding.

Android Studio or `adb install` avoids most of the "Allow restricted settings" friction that sideloaded apps hit on Android 13 and later.

## Debug and release APKs
| Build | Command | Output |
|---|---|---|
| Debug | `.\gradlew.bat :app:assembleDebug` | `app\build\outputs\apk\debug\app-debug.apk` |
| Release | `.\gradlew.bat :app:assembleRelease` | `app\build\outputs\apk\release\` (the `.apk` in that folder) |

- The app is version 0.2.0 (`versionCode` 2).
- The **release build is signed with the debug key** for now, so that Google sign-in (set up for that key's SHA-1) keeps working in an APK you hand to friends. It is not debuggable. Minify is off.
- A private release key is still to do. It will need its own Google **Android** OAuth client (see [GOOGLE_SIGNIN.md](GOOGLE_SIGNIN.md)). Never commit a keystore.
- Install a release APK over a debug one with `adb install -r`; both use the same key, so the update works.

## Low-memory PCs
On an 8 GB machine with little free memory the Gradle daemon can crash ("daemon disappeared") or the Kotlin compiler can report "Not enough memory". What worked:

Put these in your **user-level** `gradle.properties` (`%USERPROFILE%\.gradle\gradle.properties`, or in `GRADLE_USER_HOME` if you moved it to another drive), not in the repo:
```properties
org.gradle.jvmargs=-Xmx1800m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8
org.gradle.parallel=false
org.gradle.workers.max=2
kotlin.compiler.execution.strategy=in-process
kotlin.daemon.jvmargs=-Xmx1g
```
Close other apps (browsers use a lot of memory) and run one Gradle build at a time. If the C: drive is nearly full, point `GRADLE_USER_HOME` and the SDK at another drive.

## Testing
- **Unit tests (JVM), 138 at the last run:**
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest
  ```
  They cover the parsers, the deduper, the learning engine, pace and budget maths, exports, split, spread, profile rules, password hashing and the account rules.
- **On a phone:** work through [TEST_CHECKLIST.md](TEST_CHECKLIST.md).
- **Real messages:** keep real bank messages for tests in `app/src/test/resources/private/`. That folder is git-ignored. Only redacted fixtures may be committed.
- Instrumented tests (Room migrations, Compose UI, emulator SMS injection) are planned and not written yet.

## Google sign-in setup
Sign-in uses Google's Credential Manager and needs a **Web client ID** from the Google Cloud console. It is a one-time, free setup. Full steps, the signing-key fingerprint command and troubleshooting are in **[GOOGLE_SIGNIN.md](GOOGLE_SIGNIN.md)**. In short:
1. Create a Google Cloud project and an OAuth consent screen (External, Testing, add test users).
2. Create an **Android** OAuth client with package `com.tide` and your signing key's SHA-1.
3. Create a **Web application** OAuth client and copy its client ID.
4. Put `googleWebClientId=...` in `local.properties` and rebuild.

Without a client ID the app still works: the Google buttons say sign-in is not set up, and email sign-in or skipping still work. Only emails added as **test users** can sign in with Google while the consent screen is in Testing mode.

## How the account works
Decisions D-27 and D-29 in [DECISIONS.md](DECISIONS.md) have the reasoning.
- **Local only.** There is no server. One account per phone is kept in the settings DataStore: name, email, a PBKDF2 salt and hash (never the password), whether Google is connected, and whether a session is active.
- **Password hashing:** `PasswordHasher` uses PBKDF2WithHmacSHA256, 120,000 iterations, a random 16-byte salt, and a constant-time compare.
- **Google and email share one identity.** Connecting Google requires the Google email to match the account email (case-insensitive). On a fresh phone, Continue with Google creates a Google-only account. If an email account has no Google connected, Continue with Google asks for the password first.
- **Sign out** ends the session and keeps the account. **Delete account** and **Forgot password?** remove the account and profile and keep payments.
- **Profile** (name, birth date, mobile, city, monthly income) is optional and stays on the phone. It is included in Auto Backup, with the hash.
- The account names the user inside the app. It does not protect payment data; app lock does.
- `trackFromMillis` is set to midnight on the first day the inbox scanner runs, so imports never go earlier.

## Permissions
All are optional; manual entry always works.

| Permission | Why | If denied |
|---|---|---|
| `RECEIVE_SMS`, `READ_SMS` | Notice bank payment messages and rescan the inbox | No SMS capture |
| Notification listener | Read UPI-app (GPay, PhonePe, Paytm) alerts | No capture from app alerts |
| `SYSTEM_ALERT_WINDOW` (display over other apps) | Capture card, quick-add card, floating button | Notifications instead; no floating button; tile opens a separate screen |
| `POST_NOTIFICATIONS` | Heads-up capture notifications, budget alerts, the "Quick add is on" notice | Those alerts are lost |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Keep capture from being paused | Capture may be delayed; rescan on open catches up |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | The floating button, shake and back-tap service | Those triggers are unavailable |
| `RECEIVE_BOOT_COMPLETED` | Restart the quick-add service after a reboot | Triggers return when the app is next opened |
| `VIBRATE` | Short buzz when the quick-add card opens | No vibration |
| `USE_BIOMETRIC` | App lock | App lock unavailable |
| `HIGH_SAMPLING_RATE_SENSORS` | Back-tap detection at a fast sensor rate | Falls back to a slower rate and may miss taps |

There is **no Internet permission**, by design.

## Project structure
```
app/src/main/java/com/tide/
  account/        Local account (email and password hash) and Google sign-in (Credential Manager)
  capture/        SMS receiver, notification listener, inbox scanner, capture orchestrator, presenter, fallback
  data/           Room database (entities, DAOs, migrations), repositories, DataStore settings
  di/             Hilt modules
  domain/         parse, dedupe, learn, money, model (split, spread, profile rules) and repo interfaces
  overlay/        System overlay windows (capture card, pill, quick-add card)
  quickadd/       Quick add launcher, shake and back-tap detectors, foreground service, boot receiver
  security/       App lock gate, CSV and JSON export
  ui/             Compose screens: home, activity, budgets, insights, txn, add, capture, categories, habits,
                  login, profile, onboarding, settings, nav, design
  widgets/        Glance widgets and the Quick Settings tile
```
Stack: Kotlin, Jetpack Compose (Material 3), Room (database version 3, with migrations), DataStore, WorkManager, Hilt, Navigation Compose, Glance, BiometricPrompt, Credential Manager. Versions are in `gradle/libs.versions.toml`.

## Docs index
| File | What it is |
|---|---|
| `CLAUDE.md` | Rules for Claude sessions working on this repo. Read first. |
| `docs/HANDOFF.md` | Current status, setup on a new laptop, what to do next. |
| `docs/DECISIONS.md` | Every big decision and why (D-01 to D-30). |
| `docs/ARCHITECTURE.md` | Structure, data model, capture pipeline, code map. |
| `docs/DESIGN.md` | Design system and rules. |
| `docs/BUILD_PLAN.md` | The phased build plan. |
| `docs/BUILD_CONTRACTS.md` | Class names and signatures shared between parts. |
| `docs/TEST_CHECKLIST.md` | Step-by-step test plan for a phone. |
| `docs/GOOGLE_SIGNIN.md` | Google sign-in setup guide. |
| `design/tide-app.html` | Clickable design prototype (source in `design/src/`). |

## Status
| Area | State |
|---|---|
| Build | Debug and release APKs build. 138 unit tests pass. |
| Real phone (Motorola Edge 50 Neo, Android 16) | Install and run; permissions; Test capture; capture card over other apps and its 20-second timeout; confirming a guess; floating button; shake; quick-add card with note; closing by tap outside or Back; Google sign-in; Home and Settings. |
| Not yet checked on a phone | Email account screens (create, sign in, sign out, connect Google); spread across days; split on a real payment and the "Owed to you" total; back tap (experimental, untuned); the Quick Settings tile; floating button, shake and back tap after a restart; that Auto Backup runs; widgets, app lock and export end to end. |

## Known limits
- Bank parsers were written against synthetic, redacted fixtures with HDFC wording. A real inbox rescan imports payments, but accuracy and merchant names are not reviewed. Other banks may need parser work.
- A real UPI payment, the duplicate rules with real messages, and a week of daily use are still to do.
- Instrumented tests are not written.
- Fonts (Instrument Serif, Figtree) are not bundled; system fonts are used.
- Auto Backup is the only cloud copy. There is no Drive API backup and no "restore from file" button.
- The release build uses the debug key and minify is off.
- CSV export has no split or spread columns (JSON has them).
- Insights charts and the heatmap count a spread payment on the day it was paid; budget-limit notifications use a database sum that does the same.
- The Play Store is not planned; Google restricts SMS permissions there.
- Phone-maker gestures (for example Moto gestures) cannot be hooked by an app.

## Troubleshooting
| Problem | What to try |
|---|---|
| The card does not appear over other apps | Settings, Quick pop-up (or Quick add, Floating button) needs "Display over other apps". |
| Payments are not captured from SMS | Settings, Read payment SMS must be On and the SMS permission granted. On Android 13 and later try "Allow restricted settings", then Settings, Data, Rescan past messages. |
| Notification access is greyed out | Android Settings, Apps, Tide, three-dot menu, **Allow restricted settings**, then try again. |
| Capture stops after a while | Remove battery limits for Tide (Settings, Keep running). Tide also rescans when you open it. |
| Shake opens the card by accident | Settings, Quick add, Shake strength: Hard, or turn shake off. |
| Shake or back tap does nothing | Check the "Quick add is on" notification is showing and that the phone is awake and unlocked. Try Light. |
| The app crashed on start with a sensor error | `HIGH_SAMPLING_RATE_SENSORS` must be in the manifest (it is, since 0.2.0). |
| Sign-in fails | See [GOOGLE_SIGNIN.md](GOOGLE_SIGNIN.md). Propagation can take minutes to hours; "access blocked" means the email is not a test user. |
| `sdk.dir` is invalid | Use forward slashes in `local.properties`. |
| `java.util` unresolved in `build.gradle.kts` | Add `import java.util.Properties` at the top (already done). |
| Build runs out of memory | See [Low-memory PCs](#low-memory-pcs). |
