# Tide

Tide is a personal expense tracker for Android that notices your payments instead of making you type them. When a bank SMS or a UPI-app notification arrives, a small card lets you tag the expense in one tap. It learns your habits (lunch on weekdays, the metro in the morning) to guess categories, and you can still add an expense by hand from anywhere on the phone.

- **Platform:** Android only. Native Kotlin and Jetpack Compose.
- **Region:** India first. UPI and bank SMS, HDFC wording first, then SBI, ICICI, Axis and Kotak.
- **Distribution:** a personal sideloaded APK that you build yourself. It is not on the Play Store and is not planned for it.
- **Privacy:** everything stays on your phone. There is no Tide server and no account is required.
- **Design:** a "tide" gauge shows how much of today's allowance is left. Open `design/tide-app.html` in a browser to click through the intended screens.

## Contents
1. [What you can do](#what-you-can-do)
2. [Where things are in the app](#where-things-are-in-the-app)
3. [Capture: how payments are noticed](#capture-how-payments-are-noticed)
4. [Quick add from anywhere](#quick-add-from-anywhere)
5. [Split a payment with others](#split-a-payment-with-others)
6. [Account and profile](#account-and-profile)
7. [Privacy and your data](#privacy-and-your-data)
8. [Permissions](#permissions)
9. [Install and first run](#install-and-first-run)
10. [Google sign-in setup](#google-sign-in-setup)
11. [Testing](#testing)
12. [Project structure and docs](#project-structure-and-docs)
13. [Status and roadmap](#status-and-roadmap)
14. [Troubleshooting](#troubleshooting)
15. [Screenshots](#screenshots)

## What you can do
- See how much of **today** is left on a water-level gauge, with a week strip and a month summary.
- Have bank SMS and UPI-app alerts **captured automatically**, with one-tap tagging and no duplicates.
- Let Tide **learn** which category a merchant or a time of day belongs to.
- Set **budgets** per category and get a warning at 80 percent and when you go over.
- Add an expense **by hand** in a few taps, from inside the app or from any other app.
- **Split** a payment you made for a group, so only your share counts toward your spending.
- Use **widgets**, a Quick Settings tile and app shortcuts.
- **Export** your payments as CSV or JSON, lock the app with your fingerprint or screen lock, and have your data copied to your own Google backup.

## Where things are in the app
The bottom bar has **Home**, **Activity**, a **+** button (add an expense), **Budgets** and **Insights**. **Settings** is the cog at the top right of Home.

| Feature | Where to find it |
|---|---|
| Today gauge, pace line, "spent of allowance" | Home, top |
| Last 7 days and the month card | Home, below the gauge |
| Payments that need a category | Home, "Needs a quick tag"; Activity, "Needs tagging" filter |
| Couldn't read queue (messages Tide could not parse) | Home and Activity, with "Add by hand" and "Ignore" |
| Owed to you total (from split payments) | Home, below the payment lists |
| Learned habits line | Home, bottom; full list under Settings, Learned habits |
| All payments, filters by category, search | Activity |
| Change a payment: merchant, category, note, split, delete | Tap any payment |
| Category limits, pace markers, move spare budget | Budgets, then tap a category |
| Donut chart, rhythm heatmap, top places | Insights |
| Categories and merchants | Settings, Categories and merchants |
| Capture switches and pop-up style | Settings, Capture |
| Floating button, shake, back tap | Settings, Quick add |
| Spread a payment across days (monthly bill, big grocery run) | Capture card, quick-add card, payment screen |
| Tile and phone-gesture steps for your phone brand | Settings, Quick add, Tile and phone gestures |
| Daily allowance and monthly limit | Settings, Budget |
| App lock, keep original message text | Settings, Privacy |
| Export CSV, save a JSON backup file, rescan past messages, test capture, reset learned habits, show onboarding again | Settings, Data |
| Sign in, create an account, edit your profile, connect Google, sign out | Settings, Account |

## Capture: how payments are noticed
1. A bank SMS arrives, or a UPI app (GPay, PhonePe, Paytm) posts a payment notification.
2. Tide checks the sender (bank sender IDs only, personal chats are ignored), decides whether it is a debit or credit, and drops OTP and promotional messages. OTP text is never stored.
3. A bank-specific parser reads the amount, merchant, account tail, reference number and time. If that fails, a generic parser tries. If the message looks like money but cannot be read, it goes to the **Couldn't read** queue instead of being dropped.
4. Tide pairs it with any matching payment so you never get duplicates (see below), then guesses a category.
5. You see one of three things, depending on how sure Tide is and how you set **Pop-up style**:
   - **Capture card:** a card over whatever app is open, with category chips, a Note button and a Split row. It moves itself to the review list after 20 seconds if you ignore it.
   - **Auto-saved pill:** when confidence is at or above your threshold (default 90 percent) and Pop-up style is "Save when sure", a small pill appears with **Undo**.
   - **Heads-up notification:** if the "display over other apps" permission is off or the card cannot be drawn, a notification with category buttons appears instead. Tapping a category saves it.

**No duplicates.** One payment can arrive as a bank SMS and a UPI-app alert. Tide pairs them as one payment: the same reference number, otherwise the same direction and exact amount within 10 minutes. A payment holds at most one SMS and one alert, so two real ₹20 chai payments stay two. Rescanning your inbox never re-adds a message.

**Rescan.** Tide rescans your SMS inbox when you open the app and on a schedule, so payments missed while the phone was busy are recovered. Rescan also lives under Settings, Data. A rescan never goes back further than 30 days, and never before **the first day the app scanned**. That start day is stored once, so clearing the app data restarts tracking from that day.

**Learning.** Tide first uses a built-in merchant list, then your own rules ("Always tag this merchant"), then habits (weekday group, hour window, amount band), then a statistical fallback. A weekly job mines habits (at least 6 similar payments) and spots recurring bills. You can pause or forget any habit under Settings, Learned habits.

## Quick add from anywhere
Quick add is a small card with a number pad, category chips, an optional **Note**, and a **Paid for a group?** split row. It saves a cash expense. All the ways to open it live on one screen: **Settings, Quick add**.

| Way to open it | What it needs | Notes |
|---|---|---|
| Floating button | "Display over other apps" | A small ₹ button you can drag. Tap it to open the card. |
| Shake to add | Nothing extra; a small "Quick add is on" notification stays visible | Strength: Light, Medium or Hard. Three quick jolts open the card. |
| Double tap on the back (experimental) | Same notification | Uses the motion sensor. Strength: Light, Medium or Hard. A knock on a table can set it off, and soft taps can be missed. |
| Quick Settings tile | Add the "Add expense" tile to your panel (swipe down twice, tap the pencil) | Opens the card over the current app with the screen dimmed. |
| "Tide quick add" launcher entry | Nothing | A second app entry that opens the card. Phone gesture settings that let you pick an app may offer it. |
| "Quick add" app shortcut | Nothing | Long-press the Tide icon. Also listed by shortcut pickers. |

How it behaves:
- Shake, back tap and the floating button work only while the phone is awake and unlocked, so a pocket or a bag never opens it.
- The card gives a short **vibration** when it opens. It follows your phone's notification vibration rules, so it is silent in Do Not Disturb or silent mode.
- It closes when you tap **outside** it or press **Back**. A tap outside also reaches the app underneath.
- While the card is open it holds the keyboard focus, so you cannot type in the app underneath until you close it.
- The floating button, shake and back tap run in one foreground service. They come back after a restart or an app update if they were on.

**About your phone's own gestures.** Gestures built into the phone, such as Moto gestures (chop, twist, three-finger screenshot) or a phone-maker's back-tap, are part of the phone's system software. An app cannot read them or plug into them, so Tide cannot "take over" a Moto gesture. Where your phone lets you pick an app for a key or gesture (Pixel Quick Tap, a Samsung side key), choose **Tide quick add**. Otherwise use Tide's own shake, back tap or floating button. Settings, Quick add, Tile and phone gestures shows steps for the brand it detects.

## Split a payment with others
If you paid for a group dinner, only your part should count toward your spending.
- **On a capture card or the quick-add card:** use the **Paid for a group?** row. Tap + for the number of people. It shows "Your share ₹1,000. ₹3,000 owed to you." as you change it.
- **On a payment's screen:** type **Your share (₹)**, or tap "Split by 2, 3, 4 or 5". Use the **Paid back to me** switch when the others have paid you. "Not split" clears it.
- **What counts:** the full payment is kept as the real amount (so it still matches your bank SMS). Your share is what counts toward the daily allowance, budgets, category alerts, Insights and widgets.
- **Owed to you:** the rest shows as a single **Owed to you** total on Home. It drops when you mark a payment as paid back. Tide does not track who owes what.
- Equal shares round down to the paisa, so the owed amount is never short.

## Spread a payment across days
A bill that covers a whole month, or a big grocery run that lasts two weeks, should not wipe out the one day you paid it. Pick how many days it covers:
- **Just this day** (the default), **This month**, **Next 7 days**, **Next 15 days** or **Next 30 days**.
- Where: the capture card and the quick-add card (Just this day, This month, Next 30 days), and the payment screen (all five).
- The card shows the result before you save, for example "About ₹40 a day for 31 days".
- It uses your share, so it works together with splitting a payment.
- The daily gauge, the week strip and the widget count only each day's slice. Monthly totals and budgets count the whole amount; a spread that crosses a month end is split by days between the two months. Insights charts and the heatmap still show the payment on the day you paid it.

## Account and profile
Signing in is **optional**. Nothing is locked behind it, and every feature works if you skip.

- **Welcome screen:** **Sign in** or **Create account** with email and password, **Continue with Google**, **Forgot password?**, and **Continue without an account**.
- **One account per phone.** It lives in the app's private storage. Your password is saved only as a salted hash (PBKDF2), never as plain text.
- **No server, so no emailed reset.** **Forgot password?** removes the account and profile from the phone; your payments, budgets and habits stay. If you connected Google you can sign in with it instead.
- **Connect Google after an email sign-in:** Settings, Account, open your profile, **Sign-in methods**, **Connect**. The Google account must use the same email as your login, otherwise Tide refuses and names the email to pick. Once connected, **Continue with Google** signs in to the same account. Continuing with Google on a phone that has an email account with no Google connected asks you to sign in with the password first.
- **Set up your profile** (right after you create an account or first sign in with Google): name, email (read-only), birth date, mobile number (optional), city (optional) and monthly income (optional, used only to suggest an allowance). Only the name is required, and you can skip.
- **Profile screen** (Settings, Account): edit those details, connect Google, **Sign out** and **Delete account**.
- **Sign out** ends the session and returns to the welcome screen. The account, profile and payments stay on the phone. **Delete account** removes the account and profile only.
- The Home greeting uses your first name while you are signed in.
- **Honest limit:** the account names you inside the app. It does not lock your payments. Use **App lock** in Settings, Privacy for that.
- Google sign-in needs a Google Cloud client ID that you create once. See [Google sign-in setup](#google-sign-in-setup).

Account and profile details stay on your phone. The only copy leaves the phone through your own Google backup (see below), which includes the password hash.

## Privacy and your data
- **Where it is stored:** in Tide's private app storage on the phone: a SQLite database (`tide.db`) for payments, categories, merchants and habits, and a small preferences file for settings. No other app can read them.
- **No server:** nothing is uploaded by Tide. There is no analytics and no account on a Tide server.
- **Auto Backup:** Android's Auto Backup copies `tide.db` and the settings file to **your own Google backup** about once a day on Wi-Fi while charging, and restores them on a new phone with the same Google account. It only works if Google backup is switched on in your phone settings. This is the only cloud copy, and there is no other Drive integration.
- **Messages:** raw SMS text is **not stored** by default. Settings, Privacy, "Keep original message text" turns it on if you want to see the original wording on a payment. OTP text is never stored, even then.
- **Money** is stored as whole paise, never as decimals.
- **Export:** Settings, Data, **Export as CSV** or **Save a backup file** (JSON) through the system file picker. You choose Google Drive or the phone. The JSON also contains split amounts. The CSV does not yet include split columns.
- **App lock:** Settings, Privacy, App lock asks for your fingerprint or screen lock after the app has been in the background for about 30 seconds.
- **Clearing data:** Android Settings, Apps, Tide, Storage, Clear data removes everything and restarts tracking from that day.

## Permissions
Every permission is optional. Manual entry always works.

| Permission | Why Tide asks | If you say no |
|---|---|---|
| Read and receive SMS | Notice bank payment messages and rescan your inbox | No automatic capture from SMS. Add expenses by hand. |
| Notification access | Read UPI-app (GPay, PhonePe, Paytm) payment alerts | No capture from app alerts. SMS capture still works. |
| Display over other apps | Show the capture card, the quick-add card and the floating button over other apps | Captures arrive as heads-up notifications. The floating button is unavailable, and the tile opens a separate screen. |
| Notifications | Heads-up capture notifications, budget alerts, the "Quick add is on" notice | You lose those alerts. |
| Run in background (battery) | Stop the phone from pausing capture | Capture may be delayed. A rescan on app open catches up. |
| Vibrate | A short buzz when the quick-add card opens | No vibration. |
| Fingerprint or screen lock | App lock | App lock is unavailable. |
| Sensor high sampling rate | Back-tap detection | Back tap falls back to a slower rate and may miss taps. |

Sideloaded apps on Android 13 and later may need **Allow restricted settings** (Android Settings, Apps, Tide, three-dot menu) before SMS or notification access can be turned on. Installing from Android Studio or with `adb install` avoids most of this.

## Install and first run
**Requirements (Windows):** a JDK 17 or newer (21 is verified), Android SDK **platform 37.1**, build-tools and platform-tools (Android Studio's SDK Manager installs them), and Git.

1. Clone the repository and open the folder.
2. Create `local.properties` in the repo root (Android Studio writes it for you). Use forward slashes:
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
   The debug APK is at `app\build\outputs\apk\debug\app-debug.apk`. The first build downloads about 1 GB of libraries. On a PC with little free memory, lower Gradle's heap in your user-level `gradle.properties` (for example `org.gradle.jvmargs=-Xmx1800m`).
4. Turn on USB debugging on the phone (tap Build number 7 times in About phone, then Developer options, USB debugging), plug it in and accept the prompt.
5. Install: use Android Studio's Run button, or
   ```powershell
   adb install -r app\build\outputs\apk\debug\app-debug.apk
   ```
6. Open Tide. You will see the Welcome screen (sign in or skip), then onboarding. Allow the permissions you want. Each one is optional.

**Phone notes**
- **Samsung:** Settings, Battery, Background usage limits, add Tide to "Never sleeping apps".
- **Motorola:** Settings, Battery, Battery optimisation, set Tide to "Not optimised" if capture is delayed. Moto gestures cannot launch Tide's quick add; use shake, back tap or the floating button.
- **Pixel:** Settings, System, Gestures, Quick Tap can open an app. Choose **Tide quick add**.
- **Android 13 and later:** see "Allow restricted settings" above.

## Google sign-in setup
Sign-in uses Google's Credential Manager and needs a **Web client ID** that you create in the Google Cloud console. It is a one-time setup and it is free. The full steps, including the signing-key fingerprint and troubleshooting, are in **[docs/GOOGLE_SIGNIN.md](docs/GOOGLE_SIGNIN.md)**.

In short:
1. Create a Google Cloud project and an OAuth consent screen (External, Testing, add yourself as a test user).
2. Create an **Android** OAuth client with package `com.tide` and your signing key's SHA-1.
3. Create a **Web application** OAuth client and copy its client ID.
4. Put `googleWebClientId=...` in `local.properties` and rebuild.

Without a client ID the app still works: the button says sign-in is not set up and you can skip.

## Testing
- **Unit tests (JVM):**
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest
  ```
  They cover the parsers, the deduper, the learning engine, the pace and budget maths, exports and the split maths.
- **On a phone:** work through [docs/TEST_CHECKLIST.md](docs/TEST_CHECKLIST.md).
- **Real messages:** keep real bank messages for tests in `app/src/test/resources/private/`. That folder is git-ignored. Only redacted fixtures may be committed.

## Project structure and docs
```
app/src/main/java/com/tide/
  account/        Local account (email and password hash) and Google sign-in (Credential Manager)
  capture/        SMS receiver, notification listener, inbox scanner, capture orchestrator, presenter, fallback
  data/           Room database (entities, DAOs, migrations) and repositories, DataStore settings
  di/             Hilt modules
  domain/         parse, dedupe, learn, money, model and repo interfaces (no Android UI)
  overlay/        System overlay windows (capture card, pill, quick-add card)
  quickadd/       Quick add launcher, shake and back-tap detectors, foreground service, boot receiver
  security/       App lock gate, CSV and JSON export
  ui/             Compose screens: home, activity, budgets, insights, txn, add, capture, categories, habits, login, onboarding, settings, nav, design
  widgets/        Glance widgets and the Quick Settings tile
```

| File | What it is |
|---|---|
| `CLAUDE.md` | Rules for Claude sessions working on this repo. Read first. |
| `docs/HANDOFF.md` | Current status, setup on a new laptop, what to do next. |
| `docs/DECISIONS.md` | Every big decision and why (D-01 onward). |
| `docs/ARCHITECTURE.md` | Structure, data model, capture pipeline, code map. |
| `docs/DESIGN.md` | Design system and rules. |
| `docs/BUILD_PLAN.md` | The phased build plan. |
| `docs/BUILD_CONTRACTS.md` | Class names and signatures shared between parts. |
| `docs/TEST_CHECKLIST.md` | Step-by-step test plan for a phone. |
| `docs/GOOGLE_SIGNIN.md` | Google sign-in setup guide. |
| `design/tide-app.html` | Clickable design prototype (source in `design/src/`). |

## Status and roadmap
**Checked on a real phone** (Motorola Edge 50 Neo, Android 16): the app installs and runs; permissions; Test capture; the capture card over other apps; its 20-second timeout; confirming a guess; the floating button; shake to add; the quick-add card with the note field; closing the card by tapping outside or Back; Google sign-in; Home and Settings screens.

**Not yet checked on a phone:** the email account screens (create, sign in, sign out, connect Google); spreading a payment across days; using split on a real payment; the "Owed to you" total; double tap on the back (**experimental and untuned**); the Quick Settings tile; the floating button, shake and back tap after a restart; that Auto Backup actually runs; widgets, app lock and export end to end.

**Known limits**
- Bank parsers were written against synthetic, redacted fixtures with HDFC wording. Rescanning a real inbox imports payments, but its accuracy and merchant names have not been reviewed. Other banks may need parser work.
- A real UPI payment, the duplicate rules with real messages, and a week of daily use are still to do.
- Fonts (Instrument Serif and Figtree) are not bundled, so the system fonts are used.
- There is no Drive API backup. Auto Backup is the only cloud copy.
- A release build is not signed yet and minify is off. A release key will need its own Google Android client.
- The CSV export does not include split columns.
- The Play Store is not planned. Google restricts SMS permissions there.
- Phone-maker gestures cannot be hooked by an app (see Quick add).

**Roadmap:** finish the profile screens, real-payment tests, parser corpus from your own messages and more banks, bundled fonts, TalkBack and large-font pass, a signed release APK.

## Troubleshooting
| Problem | What to try |
|---|---|
| The card does not appear over other apps | Settings, Quick pop-up (or Quick add, Floating button) needs "Display over other apps". Without it you get notifications instead. |
| Payments are not captured from SMS | Settings, Read payment SMS must be On and the SMS permission granted. On Android 13 and later try "Allow restricted settings". Then Settings, Data, Rescan past messages. |
| Notification access is greyed out | Android Settings, Apps, Tide, three-dot menu, **Allow restricted settings**, then try again. |
| Capture stops after a while | Remove battery limits for Tide (Settings, Keep running). Tide also rescans when you open it. |
| Shake opens the card by accident | Settings, Quick add, Shake strength, choose **Hard**, or turn shake off. |
| Shake or back tap does nothing | Check that the "Quick add is on" notification is showing and that the phone is awake and unlocked. Try **Light**. |
| Back tap triggers on knocks or misses taps | It is experimental. Change Back tap strength, or use shake or the floating button. |
| I do not feel the vibration | It follows the notification vibration rules, so it is silent in Do Not Disturb or silent mode. |
| Sign-in fails | See the troubleshooting in [docs/GOOGLE_SIGNIN.md](docs/GOOGLE_SIGNIN.md). Skipping never blocks the app. |
| Old messages are missing | Tide only imports from the first day it scanned. Add older payments by hand. |
| Build runs out of memory | Lower `org.gradle.jvmargs` in your user-level `gradle.properties` and close other apps. |

## Screenshots
Screenshots go in `docs/screenshots/` and are added after a clean install, so they show a fresh app rather than test data. None are included yet.
