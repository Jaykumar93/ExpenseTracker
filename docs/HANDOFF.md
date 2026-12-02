# Handoff: continue on another laptop

Read `CLAUDE.md`, then this file, then `DECISIONS.md`. Last updated 2026-11-30.

## Where things stand
| Area | State |
|---|---|
| Design | Finished. Clickable prototype `design/tide-app.html` (source `design/src/`). Rules in `docs/DESIGN.md`. |
| Plan | Approved. `docs/BUILD_PLAN.md`. |
| Code | **Written, never run on a device.** 89 Kotlin files (about 9,300 lines) and 108 unit tests across `app/src/main` and `app/src/test`. |
| Compile | Kotlin compiled with **zero errors** on the first full run (2026-11-23, Windows work laptop, JDK 21, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21). |
| APK and unit tests | `:app:assembleDebug` succeeds (debug APK about 18.7 MB) and **all 108 unit tests pass** (2026-11-30). The libraries need `compileSdk` 37.1, set in `app/build.gradle.kts`. |
| On a phone | **Not tested.** The phone could not be connected to the work laptop. Everything device-specific is still unproven (see Pending decisions). |
| Emulator | Not set up. The system-image download was interrupted. Optional. |

### Build status
Update this block whenever you build.
- **2026-11-30, Windows work laptop (JDK 21, Gradle 9.9.2, AGP 9.5.2, Kotlin 2.4.21, SDK platform 37.1): `:app:assembleDebug` and `:app:testDebugUnitTest` both BUILD SUCCESSFUL.**
- Unit tests: 108 run, 0 failed (parsers 36, deduper 15, merchant normalizer 13, money maths 13, category suggester 10, export 9, habit miner 7, capture labels 5).
- Not verified: instrumented tests (none written yet), anything on a device or emulator.
- First-run fixes needed: raise `compileSdk` to 37.1, and two test helpers passed `Int` where `Long` was expected (`CategorySuggesterTest`, `HabitMinerTest`). No production code needed changes.
- Last full build: **2026-11-30, passed.** `:app:assembleDebug :app:testDebugUnitTest` succeeded; 108 of 108 unit tests pass; APK is 18.7 MB.
- Fixed on the way: two test files passed an `Int` where `Long` was expected (`CategorySuggesterTest.kt` line 62, `HabitMinerTest.kt` line 19).
- **First device run, 2026-11-30:** Motorola Edge 50 Neo, Android 16 (not the Samsung assumed elsewhere). Installed over adb, no crash.
  - Pass: permissions granted via adb (SMS, notifications, overlay, listener) show On in Settings; Test capture shows the card with the right data; the card is a real system overlay and stayed over the launcher after Home; 20 s timeout leaves it in Needs a quick tag; "Is this Food?" confirm saves with a toast.
  - Not yet tested: overlay triggered from the background by a real SMS (D-05), notification fallback, real bank SMS, dedupe with real messages, widgets, tile, app lock, export.
  - **Quick add (D-26), device test 2026-11-30:** build passes, 108 unit tests pass. Verified on the phone: the Quick add section in Settings, the foreground service starts, the floating button shows over the launcher, tapping it opens the card over another app, saving ₹10 shows "Saved ₹10 to Food", `QuickAddActivity` opens over the launcher, the shake sensor is registered. **Not verified:** a real physical shake and its strength levels, the Quick Settings tile (could not add it over adb), restart persistence, Moto-specific gesture options. The button overlaps the card title on the left edge (cosmetic).
  - After the inbox rescan the app imported 88 more payments from the real SMS inbox (Needs tagging 92). Check these for duplicates and wrong merchants; this is the first real-message run.
  - **2026-12-01 round:** added a single Quick add settings screen (floating button, shake, double tap on the back), a firmer vibration when the card opens, an optional note on the quick-add card, a better settings icon, auto backup, optional Google sign-in (needs `googleWebClientId` in `local.properties`) and payment splitting (D-27, D-28). Build passes, 113 unit tests pass. Fixed a launch crash: the back-tap detector needed `HIGH_SAMPLING_RATE_SENSORS`. Not yet verified on the phone: the sign-in screen and a real Google sign-in, using the split controls, the vibration strength, back-tap tuning, the Quick Settings tile, restart persistence, and that auto backup actually runs.
  - **2026-12-01 later:** login and profile (email and password, Google, connect Google on the same email, sign out, delete account), splitting a payment, spreading a payment across days, release APK (signed with the debug key so Google sign-in keeps working; versionName 0.3.0; later 0.3.0 adds carry-over to the next day, D-32; 0.3.1 adds motion, chart taps and back-tap changes, D-33). Build passes, 138 unit tests pass. Not yet seen on the phone: the new login, profile and spread screens. See D-29 and D-30.
  - Minor: Home month card says "0 days to go" on the last day of the month.

## What is in the repo
```
README.md                 short overview and quick start
CLAUDE.md                 rules for Claude sessions (read first)
docs/HANDOFF.md           this file
docs/DECISIONS.md         every big decision and why (D-01 to D-2x)
docs/ARCHITECTURE.md      structure, data model, pipeline, "as built" map
docs/DESIGN.md            design system and implementation notes
docs/BUILD_PLAN.md        approved phased plan with a status note
docs/BUILD_CONTRACTS.md   exact class names and signatures between the parts
docs/TEST_CHECKLIST.md    step-by-step test plan for the phone
design/tide-app.html      the prototype (open in a browser); design/src/ is its source
app/                      the Android app (package com.tide)
gradle/, gradlew*, *.kts  Gradle setup and wrapper (committed on purpose)
```
Not in the repo on purpose: `local.properties` (machine-specific SDK path), build output, signing keys, real bank messages (`app/src/test/resources/private/`). The toolchain used on the work laptop (`C:\Users\dell\tide-toolchain`) is not part of the repo.

## Set up the new laptop (Windows)
1. Install **Git** and **Android Studio** (current stable, `winget install Google.AndroidStudio` or from developer.android.com). It brings a JDK and the SDK manager.
2. `git clone <repo url>` and open the folder in Android Studio (Open, pick the folder with `settings.gradle.kts`).
3. In SDK Manager install: **Android SDK Platform 37.1** (the libraries require compileSdk 37.1), **Android SDK Build-Tools** (latest), **Platform-Tools**. If Android Studio asks, accept the SDK licences yourself.
4. Android Studio writes `local.properties` with `sdk.dir`. If you build from a terminal, create it by hand: `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`.
5. Use JDK 17 or newer (Studio's bundled JDK is fine). The build was verified with JDK 21.
6. Sync Gradle. The first sync downloads about 1 GB of libraries.

Build and test from a terminal (PowerShell), from the repo root:
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```
Debug APK: `app\build\outputs\apk\debug\app-debug.apk`.

### Connect the Samsung phone
1. Settings, About phone, Software information, tap Build number 7 times.
2. Developer options: turn on **USB debugging** (plug in, accept the prompt) or **Wireless debugging** (pair with a code).
3. `adb devices` should list the phone (`adb` is in `platform-tools`).
4. Install and run: Android Studio's Run button, or `adb install -r app\build\outputs\apk\debug\app-debug.apk`.

Samsung specifics to expect: Settings, Battery, Background usage limits: add Tide to "Never sleeping apps". On Android 13 and later a sideloaded build may need **Allow restricted settings** (App info, three-dot menu) before notification access or SMS can be granted. Installing from Android Studio over adb avoids most of this.

## What to do first on the new laptop
1. Sync, build, run the unit tests. Fix any failures and record the result in "Build status" above.
2. Run on the phone and walk through `docs/TEST_CHECKLIST.md`.
3. Answer **D-05** (see Pending decisions) and write the result in `DECISIONS.md`.
4. Add the two font files (below) and rebuild.
5. Collect 30 to 50 of your own real bank and UPI messages (redacted) into `app/src/test/resources/private/` and turn them into parser tests. Fix parsers where real wording differs.

## Known gaps and caveats
- **Fonts:** Instrument Serif and Figtree are not bundled. The app falls back to the system serif and sans-serif. To fix: download both (Google Fonts, open licence), put the `.ttf` files in `app/src/main/res/font/`, and in `ui/design/Theme.kt` replace `TideFonts.display` and `TideFonts.body` with `FontFamily(Font(R.font.xxx, ...))`.
- **Backup:** there is no direct Google Drive API backup. Settings exports CSV or JSON through the system file picker, where you can choose Drive (D-18).
- **Pop-up from the background (D-05):** not proven on a real device. A heads-up notification fallback is built.
- **Overlay with the note field:** `CaptureCardContent` has a note text field. The overlay window must become focusable when the note opens (callback `onNoteOpened`). Check this on the device, it is the likeliest place for a keyboard bug.
- **Deduper limit:** with no reference number and identical amounts, a notification for a second payment can pair with the first payment's SMS if that SMS has no notification yet. Only possible when the same amount is paid twice within 10 minutes.
- **Release build:** minify is off. No signing config yet. Debug APK is enough for personal use.
- **Parsers** were written against synthetic, redacted fixtures. Real bank wording will differ in places.

## Pending decisions
- **D-05** pop-up trigger path (overlay from the notification listener, overlay from the SMS receiver, or the notification fallback). Needs the phone.
- Whether to ever pursue a Play Store build (see D-03). Not for v1.

## How to resume with Claude
Open the repo folder in Claude Code and say: "Read CLAUDE.md and docs/HANDOFF.md, then continue." Ask Claude to add an entry to `docs/DECISIONS.md` whenever a big choice is made, to update `docs/ARCHITECTURE.md` and `docs/DESIGN.md` when structure or design changes, and to update "Build status" here when it builds.

## Standing rules (also in CLAUDE.md)
- Money is integer paise. Raw SMS text is not stored by default. OTP text is never stored.
- No duplicate entries: pair one SMS with one notification per transaction.
- Every permission is optional; manual entry always works.
- Everything stays on the phone. No server.

## Latest build log
- 2026-11-30: BUILD SUCCESSFUL for `assembleDebug` and `testDebugUnitTest` (108 tests passed). Add a line here after each build on the new laptop.
2026-11-30 (personal laptop, 8 GB RAM, C: full): JDK 21 (Microsoft OpenJDK) in E:\toolchain, SDK in E:\android-sdk, GRADLE_USER_HOME=E:\gradle-home. `local.properties` used forward slashes: `sdk.dir=E:/android-sdk`. Low RAM needed a user-level `gradle.properties` (not in the repo): `-Xmx1800m`, `kotlin.compiler.execution.strategy=in-process`, parallel off. Result: BUILD SUCCESSFUL, 108 tests, 0 failures.
