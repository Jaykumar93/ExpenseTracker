# Tide: Android build plan

> **Status (2026-11-30):** Phases 1 to 5 are written in code (foundation, capture, pop-up and learning, budgets and insights, widgets, tile, shortcuts, app lock, export). The Kotlin compiled with zero errors; unit tests and an APK build are verified in `docs/HANDOFF.md` under Build status. **Phase 0 spikes (especially the pop-up trigger, D-05) and all on-device testing are still to do** on the personal laptop with the Samsung phone; use `docs/TEST_CHECKLIST.md`. Phase 6 (hardening, parser corpus from real messages, signed release) is next after device testing.
> One change from this plan: Drive backup became a file export through the system picker (D-18).



## Context
Tide is a personal expense tracker for one user on an Android phone. It reads payment SMS and UPI-app notifications you allow, shows a small pop-up so you can tag the expense in one tap, and learns your habits (lunch on weekdays, metro in the morning) to guess categories. It also has budgets, a dashboard and manual entry for when capture is off.

Design is done and approved: the clickable Tide prototype (`C:\Expense Tracker\design\tide-app.html`, source in `design\src\`) is the visual and copy source of truth. This plan covers turning it into a working Android app.

Decisions already made
- Platform: Android only, native Kotlin and Jetpack Compose (SMS, notification access and the overlay are native APIs).
- Distribution: personal sideloaded APK first. Play Store is out of scope for v1 because Play restricts SMS permissions.
- Region: India, UPI and bank SMS first. Sample formats in the prototype are HDFC.
- Cost: free. Everything runs on the phone; no server, no database hosting. Optional backup uses the user's own Google Drive.
- v1 scope ("core loop first"): manual add, SMS and UPI-notification capture, parsing, **no duplicate entries**, capture pop-up, category learning, Home, Activity, Budgets. Insights, habit management, widgets, backup and polish follow in later phases.
- Environment: real Android phone, Android Studio not installed yet.

## Hosting and distribution
Nothing is hosted. The app and its data live on the phone, so hosting and database cost is ₹0.
- Install: APK via Android Studio over USB or wireless debugging; later a signed release APK copied to the phone.
- Source: private GitHub repository (free). Optional: GitHub Releases to hold the APK for reinstalling or updating.
- Backup (phase 5, optional): encrypted file in the user's own Google Drive app-data folder.
- Server sync or a web dashboard is out of scope. If ever wanted, Supabase, Firebase or Cloudflare free tiers can be added without changing the on-device design.
- Play Store: not for v1 (one-time fee, and SMS permission policy makes approval unlikely).

## Stack decision: native Kotlin and Compose (confirmed with the user)
React Native was considered and rejected. SMS receive, notification listener, overlay window, background work, widgets and the Quick Settings tile are all native Android APIs, so React Native would still need Kotlin modules for every core feature, a JS engine start-up in the background (slower, more likely to be killed by phone-maker battery managers), and a native view for the overlay anyway. It also still requires Android Studio and the Android SDK to build, and an iOS version could not read SMS. Compose gives live previews, one language and the smallest app.

## Architecture
Single Gradle module to start, packages by feature, layered inside (`data`, `domain`, `ui`, `capture`).

```
app/src/main/java/com/tide/
  core/design/    Theme.kt (Color, Type, Shape), components: TideGauge, Chip, Segmented, Sheet, Pill, NavBar
  data/db/        Room: entities, DAOs, migrations, seed
  data/repo/      TransactionRepo, BudgetRepo, HabitRepo, SettingsRepo (DataStore)
  domain/parse/   SenderFilter, MessageClassifier, BankParsers (HDFC first), GenericParser, UpiNotificationParser
  domain/dedupe/  Deduper
  domain/learn/   MerchantNormalizer, CategorySuggester, HabitMiner
  domain/money/   PaceCalculator, BudgetCalculator
  capture/        SmsReceiver, TxnNotificationListener, InboxScanner, CaptureOrchestrator
  overlay/        OverlayController (WindowManager), NotificationFallback, PillController
  ui/             home, activity, budgets, txn, add, onboarding, settings (ViewModel + Composable per screen)
  widgets/        (phase 5) Glance widgets, TileService, shortcuts
```

Stack: Kotlin 2.x, Compose Material 3, Navigation Compose, Hilt, Room (SQLite), DataStore, WorkManager, coroutines and Flow, kotlinx.serialization. Optional later: SQLCipher, Glance, BiometricPrompt. Dependency versions go in `gradle/libs.versions.toml` and are picked at setup time (current stable).

## Data model (Room)
- `Transaction`: id, amountPaise, direction (DEBIT/CREDIT), merchantId, rawMerchant, categoryId?, guessCategoryId?, confidence, status (OK, GUESS, NONE), taggedBy (USER, HABIT, MERCHANT_RULE), occurredAt, accountTail, refNo?, paymentMode (UPI, CARD, CASH), note, excludeFromAllowance, smsKey?, notifKey?.
- `Merchant` and `MerchantAlias`: normalised name, default category, aliases (SWIGGY*8812 → Swiggy).
- `Category`: name, icon, colour token, monthly limit, warn threshold.
- `Habit`: name, weekday set, hour window, amount band, categoryId, support count, confidence, active.
- `RawMessage` (hash only, no body unless the user opts in): sourceKey for rescan idempotency.
- Money is stored as integer paise. Unique index on `refNo` when present.

## Capture pipeline
`SMS_RECEIVED` or notification arrives → `SenderFilter` (bank sender IDs such as `XX-HDFCBK`; ignore personal chats) → `MessageClassifier` (debit, credit, OTP, promo, balance-only; only debits and credits proceed) → bank parser, else generic regex fallback → `Deduper` → `CategorySuggester` → save → show pop-up or notification.

Parsed fields: amount, direction, account tail, merchant or VPA, ref number, timestamp. Unreadable but money-shaped messages go to the "Couldn't read" queue (design screen 13), never silently dropped. OTP text is never stored.

### No duplicates (explicit requirement)
One payment can arrive as a bank SMS and a UPI-app notification. Pair them, do not collapse them:
1. Same ref number → same transaction (strongest match).
2. Else same direction, same exact amount, within a 10-minute window, and no conflicting ref → pair.
3. A transaction holds at most one SMS and one notification. A second SMS with the same amount and a different ref is a new transaction (two real ₹20 chai payments stay two).
4. Merge policy: keep the SMS for ref and account, keep the notification for the friendlier payee name.
5. Rescan idempotency: store a source key (SMS id plus body hash, notification key) so re-scanning the inbox never re-adds a message.
Covered by a table-driven test suite (see Verification).

## Learning engine
Seed dictionary (`assets/merchants_seed.json`: Swiggy, Zomato, BigBasket, Blinkit, Uber, Metro, Netflix, Jio, Apollo, and so on), then:
1. **Merchant rule:** normalised merchant maps to a category, set when the user confirms or ticks "Always tag".
2. **Habit match:** weighted frequency over weekday group, hour window, amount band and merchant, with smoothing and about a 90-day recency decay.
3. **Fallback:** naive Bayes over merchant tokens, time and amount.
Confidence tiers: at or above the user threshold (default 90%) auto-save with Undo; 50 to 90% pre-select a guess; below 50% ask. A weekly WorkManager job (`HabitMiner`) writes habits (minimum 6 occurrences) and spots recurring bills (same merchant, amount within 5%, about 30 days apart, 3 times).
Replay evaluation: replay tagged history and report top-1 accuracy. Target at least 85% after about 100 tagged payments.

## Pop-up and permissions
- Manifest: `RECEIVE_SMS`, `READ_SMS`, `POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, notification-listener service, foreground-service entries only if the spike shows they are needed.
- **Pop-up trigger is a spike, not an assumption.** Android 12 and later restrict starting foreground services and activities from the background. Candidates to test on the real phone: overlay drawn from the bound `NotificationListenerService`; overlay from the SMS receiver; guaranteed fallback is a heads-up notification with category actions (design screen 14). The result is recorded in a decision note before Phase 3.
- Compose inside a `WindowManager` overlay needs a custom LifecycleOwner, SavedStateRegistryOwner and ViewModelStoreOwner. Budget time for this.
- Sideloaded builds on Android 13 and later may need "Allow restricted settings" in App info before notification access and SMS can be granted. Installing from Android Studio over adb avoids most of this. Verify on the actual phone in Phase 0.
- Phone-maker battery killers (Xiaomi, Oppo, Vivo, OnePlus, Samsung): onboarding links to the right settings, plus a rescan of the SMS inbox on app open and a periodic rescan worker so missed payments are recovered.

## UI implementation (from the prototype)
- Tokens: copy palette, radii and spacing from `design\src\tide.css` into `Theme.kt`; light and dark. Warm tone is terracotta; category colours as in the prototype.
- Fonts: bundle Instrument Serif and Figtree (both open licence) in `res/font`.
- `TideGauge`: Compose Canvas, two drifting wave layers, animated level, dashed pace line. Respect the system "remove animations" setting.
- Layouts, copy and states are ported 1:1 from `design\src\screens.js` and `overlays.js`.
- Accessibility baseline: 48dp targets, contrast at least 4.5:1, TalkBack labels, font scaling to 200%, no colour-only state.
- Pace formulas (match the prototype): left = dayBudget minus spent today; level = left / dayBudget; pace line = fraction of waking hours elapsed (default 7 am to 11 pm); status = under, on, or over pace with a 25 rupee tolerance.

## Phases
**Phase 0: Setup and spikes (about 3 days)**
- Install Android Studio (bundled JDK, SDK), enable Developer options and wireless debugging on the phone, confirm `adb devices`.
- `git init`, `.gitignore`, project from the Compose template, version catalog, ktlint or detekt, a short `CLAUDE.md` with conventions.
- Spikes on the real phone: receive an SMS, read a GPay notification, draw an overlay from the background, test restricted-settings behaviour. Output: pop-up decision note.
- Collect 30 to 50 of your own real bank and UPI messages (kept local, redacted) as the parser test corpus.

**Phase 1: Foundation**
- Design system, theme, navigation shell, floating nav, Room schema and seed, repositories, DataStore settings.
- Home (tide, week strip, pace, today list) from the database, manual Add expense (number pad), Activity list, Transaction detail edit.
- Done when: a manual expense updates the tide and Activity, offline, in light and dark.

**Phase 2: Capture**
- Onboarding with optional permissions, `SmsReceiver`, classifier, HDFC and generic parsers, UPI-notification parser (GPay, PhonePe, Paytm), `Deduper`, orchestrator, "Needs tagging" queue, inbox rescan.
- Done when: a real HDFC SMS creates exactly one entry, and a bank SMS plus a UPI-app notification for the same payment also produce exactly one.

**Phase 3: Pop-up and learning v1**
- Capture card, auto-saved pill with Undo, notification fallback, "Test capture" in Settings.
- Seed dictionary, merchant rules, habit matching, confidence tiers, "Always tag this merchant".
- Done when: a payment shows the pop-up over another app (or the fallback notification), one tap saves it, and the next payment at that merchant is guessed correctly.

**Phase 4: Budgets and the rest of v1+**
- Budgets and limits with pace markers, limit sheet, 80% and over-limit alerts, spare-budget move, Insights (donut, heatmap), Learned habits screen with pause and forget, recurring bills.

**Phase 5: Polish and reliability**
- Empty, paused and error states, OEM battery guidance, widgets (Glance), Quick Settings tile, shortcuts, app lock, CSV export, optional Drive backup, TalkBack and dark-mode pass.

**Phase 6: Hardening and release**
- Multi-day real-world run on your phone, parser corpus growth, signed release APK, install notes. Decide later whether a Play Store version is worth pursuing.

## Risks and mitigations
| Risk | Mitigation |
|---|---|
| Bank SMS formats vary and change | Per-bank parsers plus generic fallback, "Couldn't read" queue, golden-file corpus from your real messages |
| Pop-up blocked in the background | Phase 0 spike, heads-up notification fallback always built |
| Phone maker kills the app | Onboarding guidance, rescan on open, periodic rescan worker |
| Duplicate entries | Pairing rules, unique ref index, source keys, table-driven tests |
| Play Store would reject SMS access | Personal sideload only for v1 |
| Learning is wrong early | Confidence tiers, Undo, visible and editable habits, seed dictionary |

## Verification
- **Unit tests (JVM):** parser golden files from the corpus (amount, direction, merchant, ref, OTP and promo rejection); deduper table tests (same ref, 10-minute window, two real identical payments, rescan idempotency); categorizer replay accuracy; pace and budget math against the prototype's numbers (for example 510 spent of 1,700 gives 1,190 left, 70% level).
- **Instrumented tests:** Room migrations; Compose UI tests for add-expense, confirm-guess and set-limit flows; emulator `adb emu sms send` injecting fake bank SMS through the real receiver.
- **On the phone (manual E2E checklist):** send yourself a sample bank SMS; make a real UPI payment and confirm one entry; test with the app closed and screen off; deny each permission and confirm graceful fallback; toggle dark mode, 200% font size and TalkBack.
- **Done for v1:** a week of real daily use with no duplicates, no silently missed payments, and the pop-up or fallback appearing for at least 95% of captured payments.

## Immediate next step on approval
Run Phase 0: install Android Studio, connect the phone, create the project and the spikes, then report the pop-up decision before building Phase 1.
