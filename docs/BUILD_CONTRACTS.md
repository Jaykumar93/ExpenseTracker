# Build contracts

Exact names and signatures shared between the parts of the app, so parts written separately fit together. Package root is `com.tide`, source root is `app/src/main/java/com/tide/`. If you must deviate, record it in `docs/DECISIONS.md`.

Already written (do not edit; ask the owner instead):
- `domain/model/Models.kt`, `domain/repo/Repositories.kt`, `domain/parse/ParseApi.kt`, `domain/dedupe/DedupeApi.kt`, `domain/learn/LearnApi.kt`, `capture/CaptureEvent.kt`
- `ui/design/Theme.kt`, `TideIcons.kt`, `Components.kt`, `TideGauge.kt`
- `TideApp.kt`, `IntentActions.kt`, `AndroidManifest.xml`, Gradle files, `res/values/*`, launcher icon

Rules for everyone: Kotlin only, stable AndroidX APIs, no new dependencies (use only what is in `gradle/libs.versions.toml`). Money is integer paise. 13sp minimum text, 48dp minimum targets, sentence-case copy from `design/src/*.js`. Every screen supports light and dark through `Tide.colors`. Do not store raw SMS text unless `Settings.keepOriginalText`. Code cannot be compiled yet, so be conservative with APIs and double-check imports.

## A. Domain (package `com.tide.domain.*`, pure Kotlin, JVM-testable)
- `parse.DefaultMessageParser @Inject constructor() : MessageParser` (uses internal `SenderFilter`, `MessageClassifier`, per-bank parsers for HDFC, SBI, ICICI, Axis, Kotak, plus a generic fallback, and `UpiNotificationParser` for GPay, PhonePe, Paytm packages `com.google.android.apps.nbu.paisa.user`, `com.phonepe.app`, `net.one97.paytm`).
- `dedupe.Deduper @Inject constructor()` with `fun match(candidate: ParsedTxn, existing: List<TxnKey>): MatchResult` implementing the pairing rules in `docs/ARCHITECTURE.md` (same ref pairs; else same direction, exact amount, within 10 minutes, no conflicting ref; at most one SMS and one notification per transaction; two real identical payments stay two).
- `learn.MerchantNormalizer @Inject constructor()` with `fun normalize(raw: String?): String` (stable lowercase key) and `fun display(raw: String?): String` (clean name, for example "Swiggy").
- `learn.SeedMerchants` (object, Kotlin map of normalized merchant to category) with at least 80 common Indian merchants.
- `learn.CategorySuggester @Inject constructor(normalizer: MerchantNormalizer)` with `fun suggest(merchantRaw: String?, amountPaise: Long, atMillis: Long, rules: List<MerchantRule>, history: List<Sample>, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Suggestion?` (merchant rule, then seed dictionary, then habit match over weekday group, hour window and amount band with recency decay, then naive Bayes fallback; confidence 0..100).
- `learn.HabitMiner @Inject constructor(normalizer: MerchantNormalizer)` with `fun mineHabits(history: List<Sample>, zone: java.time.ZoneId = ...): List<Habit>` (id = 0, at least 6 occurrences, fill `sampleHours`) and `fun findRecurring(history: List<Sample>, zone: ...): List<RecurringCandidate>`.
- `money.PaceStatus { UNDER, ON, OVER }`
- `money.DayStats(spentPaise: Long, leftPaise: Long, level: Float, paceLevel: Float, status: PaceStatus, paceText: String, expectedPaise: Long)`
- `money.PaceCalculator.day(spentTodayPaise: Long, dayBudgetPaise: Long, nowMillis: Long, wakeStartHour: Int, wakeEndHour: Int, zone: ZoneId = systemDefault()): DayStats` (level = left / budget clamped 0..1; paceLevel = 1 minus fraction of waking hours elapsed; 25 rupee tolerance; paceText like "₹153 under your pace", "Right on pace", "₹90 over your pace"; empty day text "A fresh day" when spent is 0 and nothing yet).
- `money.MonthStats(spentPaise: Long, leftPaise: Long, progress: Float, elapsedFraction: Float, daysLeft: Int, perDayPaise: Long)`
- `money.BudgetCalculator.month(spentMonthPaise: Long, monthBudgetPaise: Long, nowMillis: Long, zone: ZoneId = systemDefault()): MonthStats`
- `money.CategoryState { ON_TRACK, CLOSE, OVER }`; `money.BudgetCalculator.category(spentPaise: Long, limitPaise: Long, warnPercent: Int = 80): CategoryState`
- Tests in `app/src/test/java/com/tide/domain/...` (JUnit 4) with redacted synthetic fixtures. Must cover: parsers (amount, direction, merchant, ref, OTP and promo rejection, unreadable), deduper table tests, suggester, miner, pace and budget maths (510 spent of 1,700 gives 1,190 left, level about 0.70).

## B. Data, DI, capture, overlay (packages `com.tide.data.*`, `com.tide.di`, `com.tide.capture`, `com.tide.overlay`)
- Room `TideDatabase` with entities for transactions, merchants and aliases, categories, habits, habit candidates (dismissed flags), unreadable messages, and seen source keys. Money in paise. Unique index on `refNo` when present. Export schema.
- Implementations (all `@Singleton`, `@Inject constructor`) of every interface in `domain/repo/Repositories.kt`, bound with Hilt. `SettingsRepository` uses Preferences DataStore.
- Default categories seeded on first create with limits (paise): Food 600000, Transport 250000, Groceries 500000, Bills 800000, Shopping 250000, Fun 300000, Health 200000.
- `capture.CaptureOrchestrator` (@Singleton): `suspend fun handleSms(sender, body, receivedAt, smsId): Long?` and `suspend fun handleNotification(pkg, title, text, postedAt, key): Long?` returning the transaction id or null. Pipeline: parser, drop if source key already seen, dedupe against recent saved transactions (pair into the existing row instead of adding), suggest category, apply the user's auto-save threshold, save, emit `CaptureEvents`, call `CapturePresenter`, refresh widgets via `com.tide.widgets.WidgetUpdater.refresh(context)`. Unreadable money messages go to the unreadable table. Respect `Settings.smsEnabled` and `notificationAccessEnabled`.
- `capture.SmsReceiver`, `capture.TxnNotificationListener`, `capture.NotificationActionReceiver` (manifest names are fixed). Use `goAsync()` correctly in the receiver. Ignore Tide's own notifications.
- `capture.InboxScanner` (@Singleton) `suspend fun scan(sinceMillis: Long = 30 days ago): Int` reads `Telephony.Sms.Inbox` when READ_SMS is granted; idempotent through source keys.
- `capture.CaptureScheduler.schedule(Context)` (periodic WorkManager rescan about every 15 to 30 minutes and weekly habit refresh) and `capture.NotificationChannels.ensure(Context)` (channels: capture, alerts). Workers get dependencies through a Hilt `EntryPoint`.
- `capture.Permissions` (object): `smsGranted(ctx)`, `notificationsGranted(ctx)`, `overlayGranted(ctx)`, `listenerEnabled(ctx)`, `batteryUnrestricted(ctx)`, and intents `overlaySettingsIntent(ctx)`, `listenerSettingsIntent()`, `batterySettingsIntent(ctx)`, `appDetailsIntent(ctx)`.
- `capture.CaptureActions` (@Singleton, @Inject constructor): `suspend fun rescan(): Int` and `fun fireTestPayment()` (injects a fake HDFC debit of Swiggy for 142 rupees through the real pipeline).
- `capture.CapturePresenter` (object or injectable): shows the overlay card or pill when `Permissions.overlayGranted`, otherwise a heads-up notification with category action buttons (design screen 14). Pill or auto-save notification has Undo. Notification actions are handled by `NotificationActionReceiver` using `TransactionRepository`.
- `overlay.OverlayController`: draws Compose content in a `WindowManager` `TYPE_APPLICATION_OVERLAY` window with a custom Lifecycle, SavedStateRegistry and ViewModelStore owner. Uses `ui.capture.CaptureCardContent` and `ui.capture.AutoSavedPill` (from D). Card auto-dismisses after 20 seconds and is saved to the review list; pill after about 6 seconds. Ask for the Tide theme with `TideTheme`.
- Alerts: after saving, if a category crosses its warn percent or limit, post an alerts-channel notification once per crossing.
- `di` Hilt modules for database, DAOs, repositories, DataStore.

## C. Shell and main screens (packages `com.tide.ui`, `com.tide.ui.home`, `.activity`, `.budgets`, `.insights`)
- `ui.MainActivity` extends `androidx.fragment.app.FragmentActivity` (not AppCompat), `@AndroidEntryPoint`, edge-to-edge, wraps content in `TideTheme` and `com.tide.security.AppLockGate(enabled = settings.appLock, activity = this) { ... }`. Handles `IntentActions` (ADD_EXPENSE opens `AddExpenseSheet`, REVIEW opens Activity with the Needs tagging filter, BUDGETS, OPEN_TXN) in both `onCreate` and `onNewIntent`.
- Navigation host with routes: `home`, `activity`, `budgets`, `insights`, `txn/{id}`, `habits`, `categories`, `settings`, `onboarding`. Start at `onboarding` until `Settings.onboardingDone`. Floating five-slot bottom nav (Home, Activity, centre Add, Budgets, Insights) hidden on pushed routes. Add opens `AddExpenseSheet`.
- Screens and states ported from `design/src/screens.js`: Home (greeting, settings and bell buttons, `TideGauge`, status chip, last-7-days card, "Needs a quick tag" cards with Confirm and Change, learned-habit line, today list, empty state, capture-paused banner when SMS permission is missing, unreadable-message card, skeleton while loading), Activity (search, filter chips, day groups, review queue view with unreadable cards), Budgets (month card with pace marker, heads-up with shift action, category cards, add limit, rollover switch), Insights (period toggle, donut, spending rhythm heatmap, top places, habits link). Compute stats in ViewModels from repository flows and `PaceCalculator` and `BudgetCalculator` (spent counts DEBIT only and skips `excludeFromAllowance` for the daily figure).
- ViewModels are `@HiltViewModel`. Use `collectAsStateWithLifecycle`.

## D. Detail, sheets and capture UI (packages `com.tide.ui.<feature>`)
Exact composable names and signatures (C and B call these):
- `ui.txn.TxnDetailScreen(txnId: Long, onBack: () -> Unit)`
- `ui.habits.HabitsScreen(onBack: () -> Unit)`
- `ui.categories.CategoriesScreen(onBack: () -> Unit)` (Categories and Merchants tabs; tapping a category opens `LimitSheet`)
- `ui.settings.SettingsScreen(onBack: () -> Unit, onOpenHabits: () -> Unit, onOpenCategories: () -> Unit, onOpenOnboarding: () -> Unit)`
- `ui.onboarding.OnboardingScreen(onFinish: () -> Unit)` (3 steps; uses `capture.Permissions`; sets `onboardingDone`)
- `ui.add.AddExpenseSheet(initialCategory: String? = null, onDismiss: () -> Unit)` (number pad, +50/+100/+500, category chips, paid with, note, validation with focus, saves via `TransactionRepository.addManual`)
- `ui.limit.LimitSheet(category: String, adding: Boolean, onDismiss: () -> Unit)`
- `ui.common.CategoryPickSheet(title: String, subtitle: String, onPick: (String) -> Unit, onDismiss: () -> Unit)`
- `ui.capture.CaptureCardContent(event: CaptureEvent, onSave: (category: String, note: String) -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier)`
- `ui.capture.AutoSavedPill(event: CaptureEvent, onUndo: () -> Unit, modifier: Modifier = Modifier)`
- Settings uses `capture.CaptureActions` (rescan, test payment), `security.DataExporter` and the Storage Access Framework (`ActivityResultContracts.CreateDocument`) for CSV and JSON export (a user can pick Google Drive there), and `Permissions` for toggles that need system settings.

## E. Widgets, tile, shortcuts, security, export (packages `com.tide.widgets`, `com.tide.security`, `res/xml`)
- Glance widgets with receivers named in the manifest: `widgets.TodayWidgetReceiver`, `QuickAddWidgetReceiver`, `BudgetsWidgetReceiver` (each wrapping a `GlanceAppWidget`), provider XML `res/xml/today_widget_info.xml`, `quick_add_widget_info.xml`, `budgets_widget_info.xml`. Widgets read data through a Hilt `EntryPoint` to the repositories and match the Tide look (light and dark).
- `widgets.WidgetUpdater` (object) `fun refresh(context: Context)` updates all three widgets (cheap, safe to call often).
- `widgets.AddExpenseTileService` (Quick Settings tile that opens `MainActivity` with `IntentActions.ADD_EXPENSE`), drawable `res/drawable/ic_tile_wallet.xml`.
- `res/xml/shortcuts.xml` with three static shortcuts (Add expense, Review, Budgets) using `IntentActions` and strings already in `strings.xml`.
- `security.AppLockGate(enabled: Boolean, activity: androidx.fragment.app.FragmentActivity, content: @Composable () -> Unit)` using `BiometricPrompt` with device-credential fallback; shows a calm lock screen with an Unlock button when locked.
- `security.DataExporter @Inject constructor(transactions: TransactionRepository)` with `suspend fun buildCsv(): String` and `suspend fun buildJson(): String` (no raw SMS text).

---

## Changes made while building (2026-11-30)
The contract above was followed; these small additions exist in the code and are now part of it.
- `ui.capture.CaptureCardContent` has one extra trailing parameter `onNoteOpened: () -> Unit = {}`. The overlay must make its window focusable when it fires.
- `capture.CaptureOrchestrator` also has `handleSmsDetailed(..., quiet)` for rescans (saves without a pop-up).
- `capture.CapturePresenter.present(ctx, event)` is a suspend function. `OverlayController.showCard / showPill / dismiss` return false on failure so the caller falls back to a notification.
- `widgets.WidgetEntryPoint` and `widgets.WidgetSnapshot` are public helper types used by the widgets and the updater.
- `domain.dedupe.Deduper.WINDOW_MS` is public (10 minutes).
- `domain.money.DayStats.paceText` returns "A fresh day" whenever nothing has been spent.
- Settings gained Daily allowance and Monthly limit rows (they write `dayBudgetPaise` and `monthBudgetPaise`).
- Screens add system-bar insets themselves; see ARCHITECTURE.md ("Insets").
- `ui/nav/ToastHost.kt` provides `LocalToast`, a composition local that screens can call to show a toast.
