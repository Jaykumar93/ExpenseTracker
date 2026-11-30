package com.tide.ui.profile

import com.tide.ui.design.TideGroup
import com.tide.ui.design.HairlineDivider
import com.tide.account.SignInResult
import com.tide.account.GoogleSignIn
import com.tide.account.GoogleAccount
import com.tide.account.AuthResult
import com.tide.account.AccountManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Money
import com.tide.domain.model.ProfileRules
import com.tide.domain.model.Settings
import com.tide.domain.repo.SettingsRepository
import com.tide.ui.common.TideTextField
import com.tide.ui.common.tideScreen
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import com.tide.ui.design.TileShape
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settingsRepo: SettingsRepository,
    private val accounts: AccountManager,
) : ViewModel() {
    private val _initial = MutableStateFlow<Settings?>(null)
    val initial: StateFlow<Settings?> = _initial.asStateFlow()

    init {
        viewModelScope.launch { _initial.value = settingsRepo.settings.first() }
    }

    fun save(name: String, birthDate: String, phone: String, city: String, incomePaise: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepo.update {
                it.copy(
                    accountName = name, birthDate = birthDate, phone = phone, city = city,
                    monthlyIncomePaise = incomePaise, profileDone = true,
                )
            }
            onDone()
        }
    }

    /** "Skip for now": remember the choice so the setup step is not shown again. */
    fun skip(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepo.update { it.copy(profileDone = true) }
            onDone()
        }
    }

    /** Ends the session. The account, profile and payments stay on the phone. */
    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            accounts.logout()
            onDone()
        }
    }

    /** Removes the account and profile from this phone. Payments, budgets and habits stay. */
    fun deleteAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            accounts.deleteAccount()
            onDone()
        }
    }

    fun link(google: GoogleAccount, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch { onResult(accounts.linkGoogle(google)) }
    }
}

private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy")

/**
 * Profile details. In [setup] mode it is the step after signing in, with a Skip button; otherwise it is the
 * profile page in Settings, with Sign out. Only the name is required. Everything stays on the phone.
 */
@Composable
fun ProfileScreen(setup: Boolean, onDone: () -> Unit, onBack: () -> Unit, onSignedOut: () -> Unit = {}) {
    val vm: ProfileViewModel = hiltViewModel()
    val initial by vm.initial.collectAsStateWithLifecycle()
    val s = initial
    Box(Modifier.tideScreen()) {
        if (s != null) ProfileForm(s, setup, vm, onDone, onBack, onSignedOut)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileForm(s: Settings, setup: Boolean, vm: ProfileViewModel, onDone: () -> Unit, onBack: () -> Unit, onSignedOut: () -> Unit) {
    val c = Tide.colors
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var linked by remember { mutableStateOf(s.googleLinked) }
    var linkMessage by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    var name by rememberSaveable { mutableStateOf(s.accountName) }
    var birth by rememberSaveable { mutableStateOf(s.birthDate) }
    var phone by rememberSaveable { mutableStateOf(s.phone) }
    var city by rememberSaveable { mutableStateOf(s.city) }
    var income by rememberSaveable { mutableStateOf(if (s.monthlyIncomePaise > 0) (s.monthlyIncomePaise / 100).toString() else "") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    val birthDate = remember(birth) { runCatching { LocalDate.parse(birth) }.getOrNull() }
    val nameError = if (submitted && name.isBlank()) "Enter your name" else null
    val phoneError = if (submitted) ProfileRules.phoneError(phone) else null
    val birthError = if (submitted) ProfileRules.birthDateError(birthDate, today) else null
    val incomeRupees = income.toLongOrNull() ?: 0L

    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (setup) {
                Text("Set up your profile", style = TideText.section, color = c.ink)
                Text(
                    "A few details so Tide feels like yours. Only your name is needed. You can change all of this later in Settings.",
                    style = TideText.bodyStrong.copy(fontWeight = FontWeight.Normal), color = c.ink2,
                )
            } else {
                TideTopBar("Profile", onBack)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(c.accentSoft),
                    contentAlignment = Alignment.Center,
                ) { Text(ProfileRules.initials(name), style = TideText.section, color = c.accent) }
                Column {
                    Text(name.ifBlank { "Your name" }, style = TideText.title16, color = c.ink)
                    Text(s.accountEmail.ifBlank { "Not signed in" }, style = TideText.meta, color = c.ink3)
                }
            }

            TideTextField(
                value = name, onValueChange = { name = it.take(60) }, label = "Full name",
                placeholder = "Your name", error = nameError,
            )
            if (nameError != null) Text(nameError, style = TideText.meta, color = c.warn)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Email", style = TideText.meta, color = c.ink3)
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(TileShape).background(c.paper2)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(s.accountEmail.ifBlank { "Sign in with Google to add your email" }, style = TideText.bodyText, color = c.ink3)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Birth date", style = TideText.meta, color = c.ink3)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(TileShape).background(c.paper)
                        .border(1.dp, if (birthError != null) c.warn else c.line, TileShape)
                        .semantics { role = Role.Button; contentDescription = "Birth date" }
                        .clickable { showPicker = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        birthDate?.format(DATE_FORMAT) ?: "Select date",
                        style = TideText.bodyText, color = if (birthDate == null) c.ink3 else c.ink,
                        modifier = Modifier.weight(1f),
                    )
                    TideIcon("chev", tint = c.ink3, size = 18.dp)
                }
                val hint = birthError ?: birthDate?.takeIf { it <= today }?.let { "Age ${ProfileRules.age(it, today)}" }
                if (hint != null) Text(hint, style = TideText.meta, color = if (birthError != null) c.warn else c.ink3)
            }

            TideTextField(
                value = phone, onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(10) },
                label = "Mobile number (optional)", placeholder = "10 digits", keyboardType = KeyboardType.Phone, error = phoneError,
            )
            if (phoneError != null) Text(phoneError, style = TideText.meta, color = c.warn)

            TideTextField(value = city, onValueChange = { city = it.take(40) }, label = "City (optional)", placeholder = "For example Pune")

            TideTextField(
                value = income, onValueChange = { income = it.filter { ch -> ch.isDigit() }.take(8) },
                label = "Monthly income in rupees (optional)", placeholder = "For example 60000", keyboardType = KeyboardType.Number,
            )
            Text(
                if (incomeRupees > 0) "About ${Money.format(ProfileRules.dailyFromMonthly(Money.paise(incomeRupees)))} a day. Used only to suggest an allowance."
                else "Only used on this phone, to suggest a daily allowance.",
                style = TideText.meta, color = c.ink3,
            )

            if (!setup) {
                Text("Sign-in methods", style = TideText.meta.copy(fontWeight = FontWeight.SemiBold), color = c.ink3)
                TideGroup {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Email and password", style = TideText.bodyStrong, color = c.ink)
                        Text(
                            if (s.passwordHash.isNotBlank()) "On. Sign in with ${s.accountEmail}." else "Not set. This account uses Google.",
                            style = TideText.meta, color = c.ink3,
                        )
                    }
                    HairlineDivider()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Google", style = TideText.bodyStrong, color = c.ink)
                            Text(
                                if (linked) "Connected. You can sign in with Google too."
                                else "Connect it to sign in with Google. It must use ${s.accountEmail}.",
                                style = TideText.meta, color = if (linked) c.accent else c.ink3,
                            )
                        }
                        if (!linked) {
                            GhostButton(
                                "Connect",
                                onClick = {
                                    if (!GoogleSignIn.isConfigured) {
                                        linkMessage = "Google sign-in isn't set up in this build."
                                        return@GhostButton
                                    }
                                    linkMessage = null
                                    scope.launch {
                                        when (val r = GoogleSignIn.signIn(ctx)) {
                                            is SignInResult.Success -> vm.link(r.account) { res ->
                                                when (res) {
                                                    is AuthResult.Ok -> { linked = true; linkMessage = "Google connected." }
                                                    is AuthResult.Error -> linkMessage = res.message
                                                }
                                            }
                                            is SignInResult.Failed -> linkMessage = r.message
                                            SignInResult.Cancelled -> Unit
                                        }
                                    }
                                },
                                height = 48.dp,
                            )
                        }
                    }
                }
                linkMessage?.let { Text(it, style = TideText.meta, color = if (it == "Google connected.") c.accent else c.warn) }
            }
        }

        Column(
            Modifier.fillMaxWidth().background(c.paper).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CtaButton(
                if (setup) "Save and continue" else "Save changes", height = 56.dp, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    submitted = true
                    if (name.isNotBlank() && ProfileRules.phoneError(phone) == null && ProfileRules.birthDateError(birthDate, today) == null) {
                        vm.save(name.trim(), birth, phone, city.trim(), Money.paise(incomeRupees), onDone)
                    }
                },
            )
            if (setup) {
                GhostButton("Skip for now", onClick = { vm.skip(onDone) }, modifier = Modifier.fillMaxWidth(), height = 52.dp)
            } else {
                GhostButton("Sign out", onClick = { vm.logout(onSignedOut) }, modifier = Modifier.fillMaxWidth(), height = 52.dp, icon = "back")
                GhostButton("Delete account", onClick = { showDelete = true }, modifier = Modifier.fillMaxWidth(), height = 52.dp, warn = true, icon = "trash")
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete your account?") },
            text = { Text("This removes your account and profile from this phone. Your payments, budgets and habits stay.") },
            confirmButton = { TextButton(onClick = { showDelete = false; vm.deleteAccount(onSignedOut) }) { Text("Delete account") } },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } },
        )
    }

    if (showPicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = birthDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms -> birth = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString() }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) { DatePicker(state = state) }
    }
}
