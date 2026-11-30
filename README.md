# Tide

A personal expense tracker for Android that notices your payments instead of making you type them. When a bank SMS or a UPI-app notification arrives, a small pop-up lets you tag the expense in one tap. It learns your habits (lunch on weekdays, the metro in the morning) to guess categories. All data stays on your phone. No server, no account.

- **Platform:** Android, native Kotlin and Jetpack Compose. Personal sideloaded APK (not on the Play Store).
- **Region:** India first (UPI and bank SMS, HDFC first, then SBI, ICICI, Axis, Kotak).
- **Design:** the "Tide" direction: a water-level gauge shows how much of today is left. Open `design/tide-app.html` in a browser to click through every screen.

## Status
Code is written, the debug APK builds, and all 108 unit tests pass. It has not been run on a phone yet. See `docs/HANDOFF.md` for exactly where things stand.

## Start here
1. `CLAUDE.md` (rules), `docs/HANDOFF.md` (status and setup on a new laptop)
2. `docs/DECISIONS.md` (why things are the way they are), `docs/ARCHITECTURE.md`, `docs/DESIGN.md`
3. `docs/TEST_CHECKLIST.md` (how to test on a phone)

## Build
Install Android Studio and the SDK (platform 37.1, build tools, platform-tools), then from the repo root:
```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```
Debug APK: `app\build\outputs\apk\debug\app-debug.apk`.
