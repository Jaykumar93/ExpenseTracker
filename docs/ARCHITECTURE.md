# Architecture

How Tide is built. Update this file when the structure changes and add a matching entry in `DECISIONS.md`.

## Overview
A single-module native Android app (Kotlin, Jetpack Compose). All data lives in a local SQLite database on the phone. There is no server.

```
 SMS / UPI notification
          │
   SenderFilter ──► MessageClassifier ──► Parser (bank or generic)
                                              │
                                           Deduper ──► CategorySuggester
                                              │              │
                                              ▼              ▼
                                         Room database ◄─ confidence tier
                                              │              │
                              Home / Activity / Budgets   Overlay card, pill
                                   (Compose UI)           or notification
```

## Stack
Kotlin, Jetpack Compose with Material 3, Navigation Compose, Hilt, Room, DataStore, WorkManager, coroutines and Flow, kotlinx.serialization. Later: Glance (widgets), BiometricPrompt, optional SQLCipher. Versions are in `gradle/libs.versions.toml` once the project exists (see D-15 in `DECISIONS.md`).

## Package layout
```
app/src/main/java/com/tide/
  core/design/    Theme (Color, Type, Shape) and shared components: TideGauge, Chip, Segmented, Sheet, Pill, NavBar
  data/db/        Room entities, DAOs, migrations, seed data
  data/repo/      TransactionRepo, BudgetRepo, HabitRepo, SettingsRepo (DataStore)
  domain/parse/   SenderFilter, MessageClassifier, bank parsers (HDFC first), GenericParser, UpiNotificationParser
  domain/dedupe/  Deduper
  domain/learn/   MerchantNormalizer, CategorySuggester, HabitMiner
  domain/money/   PaceCalculator, BudgetCalculator
  capture/        SmsReceiver, TxnNotificationListener, InboxScanner, CaptureOrchestrator
  overlay/        OverlayController, NotificationFallback, PillController
  ui/             home, activity, budgets, txn, add, onboarding, settings (ViewModel plus Composable per screen)
  widgets/        Phase 5: Glance widgets, TileService, shortcuts
```
Dependencies point inward: `ui` and `capture` use `domain` and `data`; `domain` has no Android UI code so it is unit-testable on the JVM.

## Data model (Room)
- **Transaction**: id, amountPaise, direction (DEBIT or CREDIT), merchantId, rawMerchant, categoryId?, guessCategoryId?, confidence, status (OK, GUESS, NONE), taggedBy (USER, HABIT, MERCHANT_RULE), occurredAt, accountTail, refNo?, paymentMode (UPI, CARD, CASH), note, excludeFromAllowance, smsKey?, notifKey?
- **Merchant** and **MerchantAlias**: normalised name, default category, aliases (for example `SWIGGY*8812` maps to Swiggy)
- **Category**: name, icon, colour token, monthly limit, warn threshold
- **Habit**: name, weekday set, hour window, amount band, categoryId, support count, confidence, active
- **RawMessage**: source key only (hash), used so rescans never re-add a message
- Money is stored as integer paise. A unique index covers `refNo` when present.

## Capture pipeline
1. **Source**: `SMS_RECEIVED` broadcast, `NotificationListenerService`, or an inbox rescan on app open and by a periodic worker.
2. **SenderFilter**: only bank sender IDs (for example `XX-HDFCBK`). Personal chats are ignored.
3. **MessageClassifier**: debit, credit, OTP, promo, balance-only. Only debits and credits continue. OTP text is never stored.
4. **Parser**: bank-specific first, then generic regex. Fields: amount, direction, account tail, merchant or VPA, reference number, timestamp. Money-shaped messages that cannot be parsed go to the "Couldn't read" queue.
5. **Deduper**: see below.
6. **CategorySuggester**: see below.
7. **Save**, then show the overlay card or pill, or a heads-up notification.

### Duplicate prevention
Pair, do not collapse.
1. Same reference number means the same transaction.
2. Otherwise: same direction, exact amount, within 10 minutes, no conflicting reference.
3. A transaction holds at most one SMS and one notification. A second SMS with the same amount and a different reference is a new transaction.
4. Merge policy: keep the SMS for reference and account, keep the notification for the friendlier payee name.
5. Source keys (SMS id plus body hash, notification key) make rescans idempotent.

### Learning
1. **Merchant rule**: normalised merchant to category, set on confirm or "Always tag".
2. **Habit match**: weighted frequency over weekday group, hour window, amount band and merchant, with smoothing and about a 90-day recency decay.
3. **Fallback**: naive Bayes over merchant tokens, time and amount.
Confidence tiers: at or above the user threshold (default 90%) auto-save with Undo; 50 to 90% pre-select a guess; below 50% ask. A weekly `HabitMiner` job writes habits (at least 6 occurrences) and finds recurring bills (same merchant, amount within 5%, about 30 days apart, 3 times). Seed dictionary lives in `assets/merchants_seed.json`.

## Pop-up and permissions
- Manifest: `RECEIVE_SMS`, `READ_SMS`, `POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, a notification-listener service, foreground-service entries only if the spike shows they are needed.
- Trigger path is undecided (D-05). A heads-up notification with category actions is always built as the fallback.
- Compose inside a `WindowManager` overlay needs a custom LifecycleOwner, SavedStateRegistryOwner and ViewModelStoreOwner.
- Samsung and other phone makers kill background apps. Onboarding guides the user to the battery exemption, and the app rescans the inbox on open and periodically.

## Money maths (match the prototype)
- left = dayBudget minus spent today (excluding payments marked "leave out of allowance")
- tide level = left divided by dayBudget
- pace line = fraction of waking hours elapsed (default 7 am to 11 pm)
- status: under pace, on pace, or over pace, with a 25 rupee tolerance
- month left = monthBudget minus (month base spend plus today)

## Testing strategy
- JVM unit tests: parser golden files (amount, direction, merchant, ref, OTP and promo rejection), deduper table tests, categorizer replay accuracy, pace and budget maths.
- Instrumented tests: Room migrations, Compose flows (add expense, confirm guess, set limit), emulator `adb emu sms send` through the real receiver.
- Manual on the Samsung phone: see the checklist in `BUILD_PLAN.md`.

## Privacy and security
All data stays on the device. No network access is needed for core features. Raw SMS text is not stored by default (D-11). Real test messages stay in a git-ignored folder. App lock uses BiometricPrompt (Phase 5). Backup, if enabled, is an encrypted file in the user's own Drive.

---

## As built (2026-11-30)
The structure above was built as planned. This section records what actually exists. Source root: `app/src/main/java/com/tide/`.

### Code map
| Package | Key classes |
|---|---|
| `domain/model`, `domain/repo` | `Models.kt` (Txn, Habit, Settings, Money formatter), `Repositories.kt` (5 repository interfaces) |
| `domain/parse` | `DefaultMessageParser`, `SenderFilter`, `MessageClassifier`, `BankParsers` (HDFC, SBI, ICICI, Axis, Kotak, generic), `UpiNotificationParser` (GPay, PhonePe, Paytm, NPCI app), `Extract` |
| `domain/dedupe` | `Deduper` (`WINDOW_MS` = 10 minutes) |
| `domain/learn` | `MerchantNormalizer`, `SeedMerchants` (about 150), `CategorySuggester`, `HabitMiner` |
| `domain/money` | `PaceCalculator`, `BudgetCalculator` (`DayStats`, `MonthStats`, `CategoryState`) |
| `data/db` | `Entities`, `Daos`, `TideDatabase` (seeds 7 categories), `Mappers` |
| `data/repo` | `TransactionRepositoryImpl`, `CategoryRepositoryImpl`, `MerchantRepositoryImpl`, `HabitRepositoryImpl`, `SettingsRepositoryImpl` (Preferences DataStore) |
| `di` | `DataModule`, `RepositoryModule` (Hilt) |
| `capture` | `SmsReceiver`, `TxnNotificationListener`, `NotificationActionReceiver`, `CaptureOrchestrator`, `InboxScanner`, `CaptureScheduler` (WorkManager), `CapturePresenter`, `NotificationFallback`, `BudgetAlerts`, `CaptureActions`, `Permissions`, `NotificationChannels`, `CaptureEvents` |
| `overlay` | `OverlayController` (WindowManager overlay with its own Lifecycle, SavedState and ViewModelStore owners) |
| `ui/design` | `Theme` (tokens, fonts), `TideIcons`, `Components`, `TideGauge` |
| `ui/nav` | `TideRoot`, `Routes`, `TideBottomNav`, `ToastHost`, `AppViewModel` |
| `ui/home`, `activity`, `budgets`, `insights` | Screens and ViewModels for the four main tabs; `TagCard`, `Skeleton` |
| `ui/txn`, `habits`, `categories`, `settings`, `onboarding`, `add`, `limit`, `common`, `capture` | Detail screens, sheets, and the overlay card and pill composables |
| `widgets` | Glance `TodayWidget`, `QuickAddWidget`, `BudgetsWidget`, `WidgetUpdater`, `AddExpenseTileService` |
| `security` | `AppLockGate` (BiometricPrompt), `DataExporter`, `ExportFormat` |
Tests: `app/src/test/java/com/tide/` (domain 94, export 9, capture labels). About 108 tests in total.

### Details that differ from the original plan
- **Auto-save and credits:** see D-19. Auto-save needs Pop-up style "Save when sure".
- **Fingerprints:** capture keys messages by a sender-plus-text hash, not by SMS id (D-20). The rescan and the live receiver therefore never double-add.
- **Alerts:** `BudgetAlerts.check` runs after repository writes and after an auto-save. One alert per threshold crossing.
- **Habits reset:** `HabitRepository.clearAll()` stores a reset time in `tide_internal` SharedPreferences, so habits restart from that point and old payments stay.
- **Insets:** main screens apply status and navigation bar insets themselves; pushed screens use `Modifier.tideScreen()` (in `ui/common/Helpers.kt`). Do not add the same inset twice.
- **Overlay and the note field:** the overlay window starts non-focusable. When the capture card's note opens (`onNoteOpened`) it must become focusable so the keyboard works. Verify on a device.
- **Notification icon:** capture notifications use `R.drawable.ic_launcher_foreground`.
- **Settings budget group:** Settings has Daily allowance and Monthly limit rows (they set `dayBudgetPaise` and `monthBudgetPaise`, which the Home gauge depends on). The prototype had no such control.
- **Recurring bills list:** built from `HabitRepository.observeCandidates()`. The "A new pattern" card acts on the first candidate.

### Build facts
- Gradle 9.9.2, AGP 9.5.2 (built-in Kotlin), Kotlin 2.4.21, KSP 2.3.14, Hilt 2.60.1, Room 2.8.5, Compose BOM 2026.11.01.
- `compileSdk` 37.1 (libraries require it), `targetSdk` 36, `minSdk` 26, Java 17 target, build JDK 17 or newer (verified on 21).
- Room schema export goes to `app/schemas/` (commit it when it appears).
- Permissions in the manifest: `RECEIVE_SMS`, `READ_SMS`, `POST_NOTIFICATIONS`, `SYSTEM_ALERT_WINDOW`, `USE_BIOMETRIC`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. No foreground service is used.
