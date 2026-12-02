# Decision log

Every big decision for Tide, why it was made, and what was rejected. Newest entries go at the bottom. Add an entry whenever a decision changes the product, the architecture, the design or the way we work. If a decision is reversed, do not delete it: add a new entry and mark the old one "Superseded by D-xx".

Status values: **Decided**, **Pending** (needs a test or input), **Superseded**.

| # | Date | Decision | Status |
|---|---|---|---|
| D-01 | 2026-11-23 | Android only, native Kotlin and Jetpack Compose | Decided |
| D-02 | 2026-11-23 | Everything on-device, no backend | Decided |
| D-03 | 2026-11-23 | Personal sideloaded APK, not the Play Store | Decided |
| D-04 | 2026-11-23 | Capture from SMS and UPI-app notifications, manual entry always available | Decided |
| D-05 | 2026-11-23 | Pop-up is an overlay with a notification fallback; trigger path set by a spike | Pending |
| D-06 | 2026-11-23 | Category learning is on-device statistics, not cloud ML | Decided |
| D-07 | 2026-11-23 | Duplicates: pair one SMS with one notification, never collapse | Decided |
| D-08 | 2026-11-23 | Design direction: Tide | Decided |
| D-09 | 2026-11-23 | Refinements from the Stitch export and ui-skills | Decided |
| D-10 | 2026-11-23 | Money stored as integer paise | Decided |
| D-11 | 2026-11-23 | Raw SMS text is not stored by default | Decided |
| D-12 | 2026-11-23 | v1 scope: core loop first | Decided |
| D-13 | 2026-11-23 | India, UPI and HDFC first | Decided |
| D-14 | 2026-11-23 | Development moves to the personal laptop; phone spikes wait for it | Decided |
| D-15 | 2026-11-23 | Dependency versions | Decided (compiled 2026-11-23) |
| D-16 | 2026-11-23 | compileSdk 37.1, targetSdk 36, minSdk 26 | Decided |
| D-17 | 2026-11-23 | Build in parallel sections against written contracts | Decided |
| D-18 | 2026-11-23 | Backup is a file export through the system picker, no Drive API | Decided |
| D-19 | 2026-11-23 | Auto-save rules | Decided |
| D-20 | 2026-11-23 | Message fingerprints for rescan safety | Decided |
| D-21 | 2026-11-23 | Personal-use release settings and app lock | Decided |
| D-22 | 2026-11-23 | Fonts fall back to system until files are added | Decided |
| D-23 | 2026-11-23 | Widgets drawn with segmented bars | Decided |
| D-24 | 2026-11-23 | Toolchain installed per-user on the work laptop, outside the repo | Decided |
| D-25 | 2026-11-30 | Private GitHub repo on the personal account | Decided |

---

## D-01 Android only, native Kotlin and Compose
- **Why:** SMS receive, notification listener, overlay window, background work, widgets and the Quick Settings tile are all native Android APIs. The pop-up has to appear when the app is closed and the screen is off.
- **Rejected:** React Native (still needs Kotlin modules for every core feature, a JS engine start-up in the background, easier for phone-maker battery managers to kill, and still needs Android Studio to build). Flutter (same native-bridge cost). iOS (iPhones cannot read SMS, so it would be a different, manual-only app).
- **Consequence:** one language, smallest app, live Compose previews. No iOS version.

## D-02 Everything on-device, no backend
- **Why:** the user wants free hosting and database, and the data is sensitive. A local database costs nothing and keeps financial data on the phone.
- **Rejected:** Supabase, Firebase, Cloudflare free tiers for the core app. They stay available later for optional sync or a web dashboard without changing the on-device design.
- **Consequence:** hosting cost is zero. Backup is optional and goes to the user's own Google Drive app-data folder.

## D-03 Personal sideloaded APK, not the Play Store
- **Why:** Google Play restricts the SMS permissions to the default SMS app and a short list of exceptions. Expense tracking is not a clearly listed use, so approval is unlikely. Sideloading has no review.
- **Rejected:** Play Store release for v1; a manual-only Play version.
- **Consequence:** installs are by adb or a copied APK. Sideloaded builds on Android 13 and later may need "Allow restricted settings" in App info. Revisit a Play version after v1 only if it is worth it.

## D-04 Capture from SMS and notifications, manual entry always works
- **Why:** SMS gives bank detail (account, reference); notification access catches UPI apps (GPay, PhonePe, Paytm) that may not send SMS. The user also asked for manual entry whenever SMS is not allowed.
- **Consequence:** every permission is optional in onboarding, and the manual path is always one tap away.

## D-05 Pop-up: overlay with a notification fallback (Pending)
- **Why:** the user wants a small pop-up over whatever they are doing. Android 12 and later restrict starting foreground services and activities from the background, so whether an overlay can be drawn from the SMS receiver or the notification listener must be tested on a real phone.
- **Plan:** spike three triggers (overlay from the notification listener, overlay from the SMS receiver, heads-up notification with category actions). The notification fallback is always built.
- **Resolves when:** Phase 0 spikes run on the Samsung phone. Record the result here.

## D-06 On-device statistics for learning
- **Why:** with tens to hundreds of payments, simple methods beat heavy models and keep data private. Order: merchant rule, then habit match (weekday, hour window, amount band), then naive Bayes fallback.
- **Rejected:** cloud ML; an on-device neural model for v1 (unneeded complexity).
- **Consequence:** confidence tiers (auto-save at 90% or more by default, guess at 50 to 90%, ask below 50%), always with Undo and visible, editable habits.

## D-07 Duplicates: pair, never collapse
- **Why:** one payment can arrive as a bank SMS and a UPI-app notification. The user explicitly said "don't add duplicate entries". Collapsing by amount alone would merge two real identical payments (two ₹20 chai).
- **Rule:** same ref number pairs; otherwise same direction, exact amount, within 10 minutes, no conflicting ref. A transaction holds at most one SMS and one notification. Source keys make rescans idempotent.
- **Consequence:** table-driven tests are mandatory for this module.

## D-08 Design direction: Tide
- **Why:** five directions were compared (Tide, Orbit, Bento, Receipt, Thread). The user picked Tide, then asked to elevate Tide and Bento. Tide was then chosen as the single direction. Its signature is a water-level gauge showing how much of today is left, which suits the "peaceful" brief.
- **Rejected:** Orbit (dark arc), Bento (colour tiles), Receipt (printed slip), Thread (timeline). Bento's 20-segment meter idea was not adopted.

## D-09 Refinements from the Stitch export and ui-skills
- **Why:** the user generated a Stitch design and asked for the best of it plus ui-skills mobile guidance.
- **Adopted:** inline "needs a quick tag" cards on Home; spare-budget move; spending heatmap; pause and "new pattern" on habits; leave-out-of-allowance; capture note; amount shortcuts; privacy line under each permission; terracotta instead of amber for alerts; 13px minimum text; 12px between bordered controls; reduced-motion override; skeleton loading; inert background and focus management for sheets.
- **Rejected from Stitch:** broken logo and repeated "Niva Home" header, poetic copy that hid meaning, Settings in the bottom nav, emoji chips, stock photo, a match percentage on every row.

## D-10 Money stored as integer paise
- **Why:** floating point causes rounding errors in sums and comparisons. Display divides by 100.

## D-11 Raw SMS text not stored by default
- **Why:** privacy. Only parsed fields are kept. OTP text is never stored. A setting ("Keep original message text") lets the user opt in so the detail screen can show the source message. Rescan idempotency uses a hash, not the text.

## D-12 v1 scope: core loop first
- **Why:** get something usable daily quickly. v1 is manual add, capture, parsing, no duplicates, the pop-up, learning, Home, Activity and Budgets.
- **Later:** Insights, learned-habits management, widgets, tile, shortcuts, backup, polish.

## D-13 India, UPI and HDFC first
- **Why:** the user is in India and uses UPI. The prototype uses HDFC sample messages. Other banks are added as the user shares real samples.
- **Consequence:** per-bank parsers plus a generic fallback, and a "Couldn't read" queue so nothing is silently dropped.

## D-14 Development moves to the personal laptop
- **Why:** the phone cannot be connected to the work laptop. The user will build and test on a personal laptop.
- **Consequence:** this laptop holds the design, docs and plan. Phase 0 (Android Studio, phone pairing, spikes) happens on the personal laptop. A handoff document keeps the two in sync. The test phone is a Samsung, so One UI battery and background limits must be planned for.
- **Note:** Android Studio was installed on the work laptop before this decision, and a command-line toolchain was added there too (D-24) so the code could be compile-checked. Device testing still needs the personal laptop and the phone.

## D-15 Dependency versions (compiled)
- **Looked up 2026-11-23 from Maven and Gradle metadata (latest stable):** Gradle 9.9.2, Android Gradle Plugin 9.5.2, Kotlin 2.4.21, Compose BOM 2026.11.01, Room 2.8.5, Navigation Compose 2.10.2, DataStore 1.3.0, WorkManager 2.12.0, Activity Compose 1.13.0, Lifecycle Runtime Compose 2.11.1, Hilt 2.60.1, KSP 2.3.14, Coroutines 1.11.0, Serialization JSON 1.13.0, Hilt Navigation Compose 1.4.0.
- **Result:** the full set resolved and the Kotlin compile passed with zero errors on 2026-11-23 (Gradle 9.9.2, JDK 21). AGP 9 builds Kotlin itself, so the `kotlin-android` plugin is not applied. `androidx.hilt.navigation.compose.hiltViewModel` still compiles (it may show a deprecation warning). Extra versions added later: core-ktx 1.19.1, Glance 1.2.0, Biometric 1.1.0, AppCompat 1.8.0, SavedState 1.5.0, JUnit 4.13.2, androidx-test-junit 1.3.0. A plain `release` lookup can return a pre-release, so stable versions were chosen by hand.

## D-16 compileSdk 37.1, targetSdk 36, minSdk 26
- **Why:** the first full build failed the AAR metadata check: current AndroidX libraries (Compose 1.13, Material3 1.5, Core 1.19, Hilt navigation 1.4, Navigation 2.10) require compiling against API 37 or 37.1. An earlier web lookup said API 36 was the newest, which was out of date.
- **Decision:** compile against 37.1 (`compileSdk { version = release(37) { minorApiLevel = 1 } }`), keep targetSdk 36 so runtime behaviour changes are adopted deliberately, minSdk 26 (Android 8) for adaptive icons and notification channels.
- **Consequence:** install SDK Platform 37.1 on every machine.

## D-17 Build in parallel sections against written contracts
- **Why:** the app is large. Five independent parts (domain, data and capture, shell and main screens, detail screens and sheets, widgets and security) were written at the same time against `docs/BUILD_CONTRACTS.md`, which fixes every shared class name and signature.
- **Result:** the parts compiled together with zero errors on the first full run.
- **Rule going forward:** if a shared signature changes, update `BUILD_CONTRACTS.md` in the same change.

## D-18 Backup is a file export through the system picker
- **Why:** a Google Drive API backup needs OAuth setup and Google Play services, which is out of proportion for a personal app. The system file picker (Storage Access Framework) can save to Google Drive anyway.
- **Decision:** Settings offers "Export as CSV" and "Save a backup file" (JSON). No raw SMS text is exported. There is no import yet.
- **Rejected:** direct Drive API, Firebase, any server.

## D-19 Auto-save rules
- A payment is saved without asking only when Pop-up style is "Save when sure" and confidence is at or above the threshold (default 90%). With "Ask every time" the card always appears.
- Credits (money in) are saved as done and never ask for a category.
- Inbox rescans also auto-save sure payments so old history does not flood the review list, and they show no pop-up.
- Pace text reads "A fresh day" whenever nothing has been spent yet, even late in the day.

## D-20 Message fingerprints for rescan safety
- **Why:** a live SMS has no id, a rescanned one does, so ids cannot be the key.
- **Decision:** the capture code fingerprints sender plus message text (the parser's source key hashes sender, body and day). A repeat within 2 minutes counts as a duplicate. The saved transaction table has no sms or notification key columns; a separate table of seen fingerprints covers rescans. Only hashes are stored, never the text (D-11).

## D-21 Personal-use release settings and app lock
- Release minification is off and there is no signing config; the debug APK is enough for personal use.
- App lock uses BiometricPrompt with a device-credential fallback, relocks after about 30 seconds in the background, and stays unlocked if the phone has no screen lock (so the user is never trapped). Android 10 and older use biometrics only.

## D-22 Fonts fall back to system until files are added
- **Why:** the font files were not downloaded during the build. `TideFonts.display` and `TideFonts.body` in `ui/design/Theme.kt` use system serif and sans-serif.
- **To finish:** add Instrument Serif and Figtree TTFs to `res/font` and switch the two values (steps in HANDOFF.md).

## D-23 Widgets drawn with segmented bars
- **Why:** Glance has no Canvas. The Today widget shows its water level as a stack of 10 segments and the Budgets widget uses 16-segment bars. Colours follow Tide tokens in light and dark. Every widget button uses a distinct `tide://` URI so PendingIntents do not merge.

## D-24 Toolchain installed per-user on the work laptop, outside the repo
- Gradle 9.9.2, JDK 21 (Temurin), the Android command-line tools, SDK platform 36 and platform-tools were installed under `C:\Users\dell\tide-toolchain` without admin rights, each verified against its published SHA-256. Android Studio was also installed with winget.
- This is machine-specific and not part of the repo. On the new laptop use Android Studio's own SDK manager instead (HANDOFF.md).

## D-25 Private GitHub repo on the personal account
- The code lives in a **private** repository on the user's personal GitHub account (jaykumar) so it can be cloned on the personal laptop.
- The work laptop's git identity (a company name and email) must not be used for it. The repo gets a local-only identity: the GitHub username with GitHub's no-reply email, so no work or personal email is published.
- Never commit: `local.properties`, signing keys, real bank messages, build output (all in `.gitignore`).

## D-26 Quick add: one card, several triggers, no OEM gesture hooks
Date 2026-11-30. The user wanted a gesture or key to enter an expense by hand from anywhere on the phone, mapped to whatever the phone offers.
- Phone-maker gestures (Moto chop and twist, Samsung and Pixel features) are closed lists; an app cannot read them or register into them. So Tide cannot build a menu of "every gesture your phone has".
- Instead: one shared card (`QuickAddCard`) opened by triggers Tide owns: Quick Settings tile, floating button, shake. Settings, Phone gestures and shortcuts shows brand-specific steps (Motorola, Samsung, Pixel, other) and a button to the right system settings.
- `QuickAddActivity` is also a launcher entry named "Tide quick add", so any gesture or key that can open an app (Pixel Quick Tap, Samsung side key) can pick it.
- The floating button and shake run in one foreground service (`QuickTriggerService`, type specialUse) with a minimal notification. Shake fires only when the phone is awake and unlocked. The service restarts after boot or an app update.
- Quick add saves a cash expense with the category as its label. No note field, so the overlay never needs focus or the keyboard.
- Not built: back-tap detection and an accessibility-service key hook (sensitive permission, unreliable).

## D-27 Auto backup to the user's Google account, optional Google sign-in (changes D-18)
Date 2026-12-01.
- Android Auto Backup is on (`allowBackup`, with `data_extraction_rules.xml` and `backup_rules.xml`). It copies only `tide.db`, `tide.db-wal` and the settings DataStore file to the user's own Google Drive backup, and restores them on a new phone with the same Google account. No server, no extra setup. Needs Google backup switched on in the phone settings.
- Google sign-in (Credential Manager) is optional and only shows the name and email in the app. Nothing is locked behind it and nothing is verified by a server. Skip always works.
- The Web client ID lives in `local.properties` as `googleWebClientId` (git-ignored) and reaches the app as `BuildConfig.GOOGLE_WEB_CLIENT_ID`. Without it the button says sign-in is not set up. An Android OAuth client is needed for each signing key's SHA-1 (debug key and the future release key).
- Imports never go earlier than `trackFromMillis`, set to midnight on the first day the app scans. Clearing app data restarts tracking from that day.

## D-28 Splitting a payment with others
Date 2026-12-01.
- A payment keeps its full amount (so it matches the bank SMS and dedupe is unaffected). `sharePaise` (nullable) is the user's part; `owedSettled` marks the others as paid back.
- `Txn.myPaise` (share, else full amount) is what budgets, Insights, widgets, the daily allowance and category alerts count. `Txn.owedPaise` feeds the "Owed to you" total on Home.
- Equal split by number of people (rounds down, so the owed part is never short), or a typed share on the payment screen. No names or per-person settling; that stays out of scope.
- Database version 2, with a migration that adds the two columns.

## D-29 Local email account, with Google connectable only on the same email
Date 2026-12-01. There is no server, so an email account can only live on the phone.
- One account per phone, kept in the DataStore settings: name, email, a PBKDF2 salt and hash (never the password), whether Google is connected, and whether a session is active.
- Google sign-in and email sign-in share one identity. Connecting Google needs the Google email to match the account email. On a fresh phone, Continue with Google creates a Google-only account.
- Sign out ends the session and keeps the account. Delete account and "Forgot password?" remove the account and profile and keep payments. There is no emailed reset.
- The account identifies the user inside the app; it does not protect payment data. App lock remains the protection. The hash is part of the Auto Backup (D-27).
- Profile fields (birth date, mobile, city, monthly income) are optional and stay on the phone.

## D-30 Spreading a payment across days
Date 2026-12-01. A payment can cover several days (a monthly bill, a big grocery run).
- `spreadStart` and `spreadDays` on each payment; choices are Just this day, This month, Next 7, 15 and 30 days. Database version 3.
- `Txn.countedIn(from, to)` gives the part of your share that falls in a period. Leftover paise go to the earliest days so the parts always add up. The daily gauge, week strip, widgets, Budgets and the monthly total use it.
- Insights charts and the heatmap, and the budget-limit notifications (a SQL sum), still count the payment on the day it was paid.

## D-31 The repo is public and the shared APK lives in it
Date 2026-12-01. This changes the "private repository" part of D-25: GitHub shows the repo as public.
- The release APK is kept in `downloads/` (with `SHA256SUMS.txt`) and linked from the README. `.gitignore` allows `downloads/*.apk` and ignores every other APK.
- The APK is signed with the debug key so the registered Google sign-in fingerprint still matches. A private release key replaces this before any wider release; it needs its own Android OAuth client (docs/GOOGLE_SIGNIN.md).
- Everything public is either placeholder data (design screenshots, promo video) or the GitHub no-reply identity. `local.properties` (SDK path, Google client ID) stays git-ignored.
- Each new APK adds about 14 MB to git history. Moving downloads to GitHub Releases would avoid that and give a download count.
- The release build skips the `lintVitalAnalyzeRelease` check on this 8 GB machine (it runs out of memory). Run it on a machine with more memory before a wider release.


## D-32 Carry-over to the next day is a setting, based on the daily allowance
Date 2026-12-01. Off by default (Settings, Budget).
- When on, today's allowance is the daily allowance plus what each finished day left (or minus what it overspent) since the later of the month start and the day it was switched on. Days before it was switched on never count as saved money. Each month starts again at the plain allowance.
- The base is the existing Daily allowance, not the monthly limit, because that allowance already skips payments marked "exclude from allowance" (rent, big bills).
- It is computed from payments each time, nothing extra is stored, so editing or back-dating a payment fixes the numbers. A large overspend can take today's allowance to zero; Home says so.
- The in-app Add sheet now has the same split and spread rows as quick add.

## D-33 Motion rules, quick-add behaviour and back-tap limits (0.3.1)
Date 2026-12-02.
- **Motion.** One file (`ui/design/Motion.kt`) holds the rules: 140 ms for presses, 260 ms for cards and screens, about 600 ms for charts, an ease-out curve for things arriving and ease-in for leaving, and a spring for the quick-add card. Everything becomes near instant when the system animation scale is off. A spring must never drive padding or sizes (it overshoots below zero and crashes); the switch thumb uses an offset for that reason.
- **Quick add stays open.** The quick-add and capture cards have no timer. Only the small auto-saved pill (with Undo) hides itself. A tap outside closes the quick-add card only while nothing is typed; Back first puts the keyboard away, then closes. While the note field has the keyboard the card shows only the amount, the note and the buttons.
- **Back tap.** Measured on a Motorola Edge 50 Neo held in one hand: bottom taps turn the phone the opposite way (about -1 to -1.9 rad/s) and are rejected, but top and centre cannot be told apart, so both are accepted. A first tap is ignored while the phone is being carried (large rotation just before it). The three strength levels are 4.5, 6.0 and 8.5 m/s2 of jolt.
- **Charts.** The weekly bars, the category donut and the spending rhythm squares show their amount when tapped.
