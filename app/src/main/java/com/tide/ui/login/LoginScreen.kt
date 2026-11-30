package com.tide.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tide.account.AccountManager
import com.tide.account.AuthResult
import com.tide.account.GoogleSignIn
import com.tide.account.SignInResult
import com.tide.domain.model.ProfileRules
import com.tide.ui.common.TideTextField
import com.tide.ui.common.tideScreen
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Segmented
import com.tide.ui.design.Tide
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class AuthViewModel @Inject constructor(private val accounts: AccountManager) : ViewModel() {
    fun register(name: String, email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch { onResult(accounts.register(name, email, password)) }
    }

    fun login(email: String, password: String, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch { onResult(accounts.login(email, password)) }
    }

    fun google(account: com.tide.account.GoogleAccount, onResult: (AuthResult) -> Unit) {
        viewModelScope.launch { onResult(accounts.loginWithGoogle(account)) }
    }

    fun skip(onDone: () -> Unit) {
        viewModelScope.launch {
            accounts.continueWithoutAccount()
            onDone()
        }
    }

    /** Forgot password: there is no server to email a link, so the account is removed from this phone. */
    fun resetAccount(onDone: () -> Unit) {
        viewModelScope.launch {
            accounts.deleteAccount()
            onDone()
        }
    }
}

/**
 * Sign in or create an account with email and password, or continue with Google, or skip. The account lives
 * on this phone only (there is no server). [onDone] gets whether someone signed in, and whether the profile
 * step still needs to be shown.
 */
@Composable
fun LoginScreen(onDone: (signedIn: Boolean, needsProfile: Boolean) -> Unit) {
    val vm: AuthViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = Tide.colors
    val body = TideText.bodyStrong.copy(fontWeight = FontWeight.Normal)

    var mode by remember { mutableIntStateOf(0) } // 0 sign in, 1 create account
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var showReset by remember { mutableStateOf(false) }

    fun handle(r: AuthResult) {
        busy = false
        when (r) {
            is AuthResult.Ok -> onDone(true, r.needsProfile)
            is AuthResult.Error -> message = r.message
        }
    }

    val creating = mode == 1
    val nameError = if (submitted && creating) ProfileRules.nameError(name) else null
    val emailError = if (submitted) ProfileRules.emailError(email) else null
    val passwordError = if (submitted) {
        if (creating) ProfileRules.passwordError(password) else if (password.isEmpty()) "Enter your password" else null
    } else null
    val confirmError = if (submitted && creating && confirm != password) "The passwords don't match" else null

    Box(Modifier.tideScreen()) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.size(72.dp).clip(CircleShape).background(c.accentSoft), contentAlignment = Alignment.Center) {
                TideIcon("wallet", tint = c.accent, size = 36.dp)
            }
            Text("Tide", style = TideText.screenTitle, color = c.ink, textAlign = TextAlign.Center)
            Text(
                "Know where your money goes, without typing it in.",
                style = body, color = c.ink2, textAlign = TextAlign.Center,
            )

            Segmented(listOf("Sign in", "Create account"), mode, { mode = it; message = null; submitted = false })

            if (creating) {
                TideTextField(value = name, onValueChange = { name = it.take(60) }, label = "Full name", placeholder = "Your name", error = nameError)
                nameError?.let { Text(it, style = TideText.meta, color = c.warn, modifier = Modifier.fillMaxWidth()) }
            }
            TideTextField(
                value = email, onValueChange = { email = it.trim().take(100) }, label = "Email",
                placeholder = "you@example.com", keyboardType = KeyboardType.Email, error = emailError,
            )
            emailError?.let { Text(it, style = TideText.meta, color = c.warn, modifier = Modifier.fillMaxWidth()) }
            TideTextField(
                value = password, onValueChange = { password = it.take(64) }, label = "Password",
                placeholder = if (creating) "At least 8 characters, letters and numbers" else "Your password",
                keyboardType = KeyboardType.Password, error = passwordError,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            )
            passwordError?.let { Text(it, style = TideText.meta, color = c.warn, modifier = Modifier.fillMaxWidth()) }
            if (creating) {
                TideTextField(
                    value = confirm, onValueChange = { confirm = it.take(64) }, label = "Confirm password",
                    placeholder = "Type it again", keyboardType = KeyboardType.Password, error = confirmError,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                )
                confirmError?.let { Text(it, style = TideText.meta, color = c.warn, modifier = Modifier.fillMaxWidth()) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.heightIn(min = 48.dp).semantics { role = Role.Button }
                        .clickable { showPassword = !showPassword }.padding(horizontal = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) { Text(if (showPassword) "Hide password" else "Show password", style = TideText.bodyStrong, color = c.accent) }
                if (!creating) {
                    Box(
                        Modifier.heightIn(min = 48.dp).semantics { role = Role.Button }
                            .clickable { showReset = true }.padding(horizontal = 4.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) { Text("Forgot password?", style = TideText.bodyStrong, color = c.accent) }
                }
            }

            CtaButton(
                text = if (busy) "Please wait" else if (creating) "Create account" else "Sign in",
                height = 56.dp, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (busy) return@CtaButton
                    submitted = true
                    message = null
                    val formOk = if (creating) {
                        ProfileRules.nameError(name) == null && ProfileRules.emailError(email) == null &&
                            ProfileRules.passwordError(password) == null && confirm == password
                    } else {
                        ProfileRules.emailError(email) == null && password.isNotEmpty()
                    }
                    if (!formOk) return@CtaButton
                    busy = true
                    if (creating) vm.register(name, email, password, ::handle) else vm.login(email, password, ::handle)
                },
            )

            Text("or", style = TideText.meta, color = c.ink3)
            GhostButton(
                text = "Continue with Google", icon = "shield", height = 52.dp, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (busy) return@GhostButton
                    if (!GoogleSignIn.isConfigured) {
                        message = "Google sign-in isn't set up in this build. Use email, or continue without an account."
                        return@GhostButton
                    }
                    busy = true
                    message = null
                    scope.launch {
                        when (val r = GoogleSignIn.signIn(ctx)) {
                            is SignInResult.Success -> vm.google(r.account, ::handle)
                            is SignInResult.Failed -> { message = r.message; busy = false }
                            SignInResult.Cancelled -> busy = false
                        }
                    }
                },
            )
            message?.let { Text(it, style = TideText.meta, color = c.warn, textAlign = TextAlign.Center) }

            Box(
                Modifier.heightIn(min = 48.dp).semantics { role = Role.Button }
                    .clickable { vm.skip { onDone(false, false) } }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Continue without an account", style = TideText.bodyStrong, color = c.ink2) }
            Text(
                "Your account stays on this phone. It names you in the app; it doesn't lock your payments. Use app lock in Settings for that.",
                style = TideText.meta, color = c.ink3, textAlign = TextAlign.Center,
            )
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset the account on this phone?") },
            text = {
                Text(
                    "Tide has no server, so it can't email you a reset link. Resetting removes the account and profile from " +
                        "this phone. Your payments, budgets and habits stay. If you connected Google, you can also use Continue with Google.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showReset = false
                    vm.resetAccount { message = "Account removed. You can create a new one." ; mode = 1 }
                }) { Text("Reset account") }
            },
            dismissButton = { TextButton(onClick = { showReset = false }) { Text("Cancel") } },
        )
    }
}
