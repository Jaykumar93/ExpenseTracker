package com.tide.ui.settings

import com.tide.account.AccountManager
import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.capture.CaptureActions
import com.tide.capture.Permissions
import com.tide.domain.model.Money
import com.tide.domain.model.PopupStyle
import com.tide.domain.model.Settings
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.security.DataExporter
import com.tide.ui.common.TideTextField
import com.tide.ui.common.TideToast
import com.tide.ui.common.digitsOnly
import com.tide.ui.common.parseRupees
import com.tide.ui.common.tideScreen
import com.tide.ui.design.BadgePill
import com.tide.ui.design.CtaButton
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.Segmented
import com.tide.ui.design.SwitchRow
import com.tide.ui.design.Tide
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideSheet
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ExportKind { CSV, JSON }

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val habits: HabitRepository,
    private val actions: CaptureActions,
    private val exporter: DataExporter,
    private val accounts: AccountManager,
) : ViewModel() {
    val settings: StateFlow<Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    /** Returns the number of payments found, or -1 if the scan failed. */
    fun rescan(onResult: (Int) -> Unit) {
        viewModelScope.launch { onResult(runCatching { actions.rescan() }.getOrDefault(-1)) }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            accounts.logout()
            onDone()
        }
    }

    fun testCapture() {
        actions.fireTestPayment()
    }

    fun resetHabits(onDone: () -> Unit) {
        viewModelScope.launch {
            habits.clearAll()
            onDone()
        }
    }

    fun export(kind: ExportKind, resolver: ContentResolver, uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                val text = if (kind == ExportKind.CSV) exporter.buildCsv() else exporter.buildJson()
                val stream = resolver.openOutputStream(uri) ?: error("Could not open the file")
                stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
            onDone(ok)
        }
    }
}

private enum class BudgetKind { DAY, MONTH }

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenProfile: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val vm: SettingsViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val c = Tide.colors
    val settings by vm.settings.collectAsStateWithLifecycle()

    var message by remember { mutableStateOf<String?>(null) }
    var resetArmed by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<BudgetKind?>(null) }
    var tick by rememberSaveable { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }

    // Re-read system permission state whenever the screen resumes (the user may have just changed it).
    val smsOk = remember(tick) { Permissions.smsGranted(ctx) }
    val listenerOk = remember(tick) { Permissions.listenerEnabled(ctx) }
    val overlayOk = remember(tick) { Permissions.overlayGranted(ctx) }
    val batteryOk = remember(tick) { Permissions.batteryUnrestricted(ctx) }

    fun openSystem(intent: Intent) {
        try {
            ctx.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            message = "This screen isn't available on your phone. Open Settings, then Apps, then Tide."
        }
    }

    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        tick++
        val granted = Permissions.smsGranted(ctx)
        vm.update { s -> s.copy(smsEnabled = granted) }
        message = if (granted) "Payment messages will be noticed." else "No access to messages. You can still add expenses by hand."
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.export(ExportKind.CSV, ctx.contentResolver, uri) { ok ->
            message = if (ok) "Saved your payments as CSV" else "Couldn't save the file. Try another location."
        }
    }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.export(ExportKind.JSON, ctx.contentResolver, uri) { ok ->
            message = if (ok) "Saved your backup file" else "Couldn't save the file. Try another location."
        }
    }

    Box(Modifier.tideScreen()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TideTopBar("Settings", onBack)

            GroupLabel("Account")
            TideGroup {
                if (settings.sessionActive && settings.accountEmail.isNotBlank()) {
                    LinkRow(
                        "smile",
                        settings.accountName.ifBlank { "Your profile" },
                        if (settings.profileDone) settings.accountEmail else "Finish your profile. " + settings.accountEmail,
                        onOpenProfile,
                    )
                    HairlineDivider()
                    LinkRow("back", "Sign out", "Your account and payments stay on this phone") { vm.logout(onSignedOut) }
                } else {
                    LinkRow("smile", "Sign in or create an account", "Email or Google. Optional.", onOpenLogin)
                }
            }

            GroupLabel("Capture")
            TideGroup {
                SwitchRow(
                    title = "Read payment SMS",
                    subtitle = "Only bank and UPI messages. Everything stays on this phone.",
                    checked = settings.smsEnabled && smsOk,
                    onChange = { on ->
                        if (!on) {
                            vm.update { s -> s.copy(smsEnabled = false) }
                        } else if (smsOk) {
                            vm.update { s -> s.copy(smsEnabled = true) }
                        } else {
                            val perms = mutableListOf(android.Manifest.permission.RECEIVE_SMS, android.Manifest.permission.READ_SMS)
                            if (Build.VERSION.SDK_INT >= 33) perms += android.Manifest.permission.POST_NOTIFICATIONS
                            smsLauncher.launch(perms.toTypedArray())
                        }
                    },
                )
                HairlineDivider()
                SwitchRow(
                    title = "Notification access",
                    subtitle = if (listenerOk) "Also catches UPI app alerts." else "Also catches UPI app alerts. Needs access in system settings.",
                    checked = settings.notificationAccessEnabled && listenerOk,
                    onChange = { on ->
                        vm.update { s -> s.copy(notificationAccessEnabled = on) }
                        if (on && !listenerOk) openSystem(Permissions.listenerSettingsIntent())
                        if (!on && listenerOk) message = "Capture from app alerts is off. You can also turn off access in system settings."
                    },
                )
                HairlineDivider()
                StatusRow(
                    icon = "layers", title = "Quick pop-up",
                    subtitle = "Show the tag card over other apps.",
                    status = if (overlayOk) "On" else "Set up", on = overlayOk,
                    onClick = { openSystem(Permissions.overlaySettingsIntent(ctx)) },
                )
                HairlineDivider()
                StatusRow(
                    icon = "battery", title = "Keep running",
                    subtitle = "Stops the phone pausing capture.",
                    status = if (batteryOk) "On" else "Set up", on = batteryOk,
                    onClick = { openSystem(Permissions.batterySettingsIntent(ctx)) },
                )
                HairlineDivider()
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pop-up style", style = TideText.bodyStrong, color = c.ink)
                    Segmented(
                        listOf("Ask every time", "Save when sure"),
                        if (settings.popupStyle == PopupStyle.ASK) 0 else 1,
                        { i -> vm.update { s -> s.copy(popupStyle = if (i == 0) PopupStyle.ASK else PopupStyle.AUTO) } },
                    )
                }
            }

            GroupLabel("Quick add")
            TideGroup {
                val onCount = listOf(settings.bubbleEnabled && overlayOk, settings.shakeEnabled, settings.backTapEnabled).count { it }
                LinkRow(
                    "layers", "Quick add",
                    if (onCount == 0) "Floating button, shake, double tap on the back" else "$onCount of 3 on",
                    onOpenQuickAdd,
                )
            }

            GroupLabel("Budget")
            TideGroup {
                LinkRow("target", "Daily allowance", Money.format(settings.dayBudgetPaise)) { editingBudget = BudgetKind.DAY }
                HairlineDivider()
                SwitchRow(
                    title = "Carry over to the next day",
                    subtitle = "Money you did not spend today is added to tomorrow. Overspending is taken off it.",
                    checked = settings.carryForwardEnabled,
                    onChange = { on ->
                        vm.update { s ->
                            s.copy(
                                carryForwardEnabled = on,
                                // Days before it was switched on never count as saved money.
                                carryStartMillis = if (on) com.tide.ui.home.Periods.startOfDay(System.currentTimeMillis()) else s.carryStartMillis,
                            )
                        }
                    },
                )
                HairlineDivider()
                LinkRow("wallet", "Monthly limit", Money.format(settings.monthBudgetPaise)) { editingBudget = BudgetKind.MONTH }
            }

            GroupLabel("Privacy")
            TideGroup {
                SwitchRow(
                    title = "App lock", subtitle = "Use your fingerprint or screen lock.",
                    checked = settings.appLock, onChange = { on -> vm.update { s -> s.copy(appLock = on) } },
                )
                HairlineDivider()
                SwitchRow(
                    title = "Keep original message text",
                    subtitle = "Off by default. Only amounts and merchants are stored.",
                    checked = settings.keepOriginalText, onChange = { on -> vm.update { s -> s.copy(keepOriginalText = on) } },
                )
                HairlineDivider()
                LinkRow("spark", "Learned habits", "See and edit what it has learned", onOpenHabits)
            }

            GroupLabel("Data")
            TideGroup {
                LinkRow("download", "Export as CSV", "Pick Google Drive or this phone") { csvLauncher.launch("tide-payments.csv") }
                HairlineDivider()
                LinkRow("cloud", "Save a backup file", "A JSON copy of your payments") { jsonLauncher.launch("tide-backup.json") }
                HairlineDivider()
                LinkRow("refresh", "Rescan past messages", "Finds payments it missed") {
                    message = "Scanning your messages…"
                    vm.rescan { n ->
                        message = when {
                            n < 0 -> "Couldn't scan. Check that message access is on."
                            n == 0 -> "Scanned your messages. Nothing new."
                            n == 1 -> "Found 1 payment that was missing."
                            else -> "Found $n payments that were missing."
                        }
                    }
                }
                HairlineDivider()
                LinkRow("sliders", "Categories and merchants", null, onOpenCategories)
                HairlineDivider()
                LinkRow("msg", "Test capture", "Fires a fake payment to preview the pop-up") {
                    vm.testCapture()
                    message = "Sent a test payment"
                }
            }

            TideGroup {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .semantics { role = Role.Button }
                        .clickable {
                            if (!resetArmed) {
                                resetArmed = true
                            } else {
                                resetArmed = false
                                vm.resetHabits { message = "Learned habits cleared" }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TideIcon("trash", tint = c.warn)
                    Column(Modifier.weight(1f)) {
                        Text(if (resetArmed) "Tap again to reset" else "Reset learned habits", style = TideText.bodyStrong, color = c.warn)
                        Text("Your payments stay. It starts learning again.", style = TideText.meta, color = c.ink3)
                    }
                }
                HairlineDivider()
                LinkRow("leaf", "Show onboarding", null, onOpenOnboarding)
            }
            Spacer(Modifier.navigationBarsPadding().height(24.dp))
        }

        TideToast(message) { message = null }
    }

    editingBudget?.let { kind ->
        BudgetSheet(
            kind = kind,
            current = if (kind == BudgetKind.DAY) settings.dayBudgetPaise else settings.monthBudgetPaise,
            onSave = { paise ->
                vm.update { s -> if (kind == BudgetKind.DAY) s.copy(dayBudgetPaise = paise) else s.copy(monthBudgetPaise = paise) }
                editingBudget = null
                message = if (kind == BudgetKind.DAY) "Daily allowance saved" else "Monthly limit saved"
            },
            onDismiss = { editingBudget = null },
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(text, style = TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = Tide.colors.ink3, modifier = Modifier.padding(start = 8.dp))
}

@Composable
private fun LinkRow(icon: String, title: String, subtitle: String?, onClick: () -> Unit) {
    val c = Tide.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TideIcon(icon, tint = c.ink2)
        Column(Modifier.weight(1f)) {
            Text(title, style = TideText.bodyStrong, color = c.ink)
            if (subtitle != null) Text(subtitle, style = TideText.meta, color = c.ink3)
        }
        TideIcon("chev", tint = c.ink2, size = 18.dp)
    }
}

/** A row that reflects a system permission and opens the matching system screen. Status is written in words. */
@Composable
private fun StatusRow(icon: String, title: String, subtitle: String, status: String, on: Boolean, onClick: () -> Unit) {
    val c = Tide.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TideIcon(icon, tint = c.ink2)
        Column(Modifier.weight(1f)) {
            Text(title, style = TideText.bodyStrong, color = c.ink)
            Text(subtitle, style = TideText.meta, color = c.ink3)
        }
        BadgePill(status, warn = !on)
    }
}

@Composable
private fun BudgetSheet(kind: BudgetKind, current: Long, onSave: (Long) -> Unit, onDismiss: () -> Unit) {
    val c = Tide.colors
    var text by remember { mutableStateOf((current / 100).toString()) }
    var showError by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    TideSheet(onDismiss) {
        Text(if (kind == BudgetKind.DAY) "Daily allowance" else "Monthly limit", style = TideText.section, color = c.ink)
        Text(
            if (kind == BudgetKind.DAY) "How much you plan to spend in a day. The tide on Home is based on this."
            else "The most you plan to spend in a month.",
            style = TideText.meta, color = c.ink3,
        )
        TideTextField(
            value = text,
            onValueChange = { text = digitsOnly(it, 8); showError = false },
            label = "Amount in rupees",
            keyboardType = KeyboardType.Number,
            error = if (showError) "Enter an amount above zero" else null,
            focusRequester = focus,
        )
        CtaButton(
            "Save", height = 56.dp, modifier = Modifier.fillMaxWidth(),
            onClick = {
                val rupees = parseRupees(text)
                if (rupees <= 0L) {
                    showError = true
                    focus.requestFocus()
                } else {
                    onSave(Money.paise(rupees))
                }
            },
        )
    }
}

