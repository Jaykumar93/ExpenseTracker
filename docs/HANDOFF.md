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
