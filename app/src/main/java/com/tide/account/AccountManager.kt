package com.tide.account

import com.tide.domain.model.ProfileRules
import com.tide.domain.repo.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

sealed interface AuthResult {
    /** [needsProfile] is true when the profile step has not been saved or skipped yet. */
    data class Ok(val needsProfile: Boolean) : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * The one account on this phone. It lives in the app's private storage, not on a server, so it identifies
 * you inside Tide but does not protect your data (app lock does). Email and Google share one identity:
 * Google can only be connected when its email matches the account email.
 */
@Singleton
class AccountManager @Inject constructor(private val settings: SettingsRepository) {

    private suspend fun current() = settings.settings.first()

    private fun same(a: String, b: String) = a.trim().equals(b.trim(), ignoreCase = true)

    suspend fun register(name: String, email: String, password: String): AuthResult {
        ProfileRules.nameError(name)?.let { return AuthResult.Error(it) }
        ProfileRules.emailError(email)?.let { return AuthResult.Error(it) }
        ProfileRules.passwordError(password)?.let { return AuthResult.Error(it) }
        val s = current()
        if (s.accountEmail.isNotBlank()) {
            return AuthResult.Error("This phone already has an account (${s.accountEmail}). Sign in with it, or reset it from the sign-in screen.")
        }
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash(password, salt)
        settings.update {
            it.copy(
                accountName = name.trim(), accountEmail = email.trim().lowercase(),
                passwordSalt = salt, passwordHash = hash, googleLinked = false,
                sessionActive = true, loginDone = true, profileDone = false,
            )
        }
        return AuthResult.Ok(needsProfile = true)
    }

    suspend fun login(email: String, password: String): AuthResult {
        ProfileRules.emailError(email)?.let { return AuthResult.Error(it) }
        if (password.isEmpty()) return AuthResult.Error("Enter your password")
        val s = current()
        if (s.accountEmail.isBlank()) return AuthResult.Error("There is no account on this phone yet. Create one first.")
        if (!same(s.accountEmail, email)) return AuthResult.Error("That email doesn't match the account on this phone.")
        if (s.passwordHash.isBlank()) return AuthResult.Error("This account uses Google. Use Continue with Google.")
        if (!PasswordHasher.verify(password, s.passwordSalt, s.passwordHash)) return AuthResult.Error("Wrong password. Try again.")
        settings.update { it.copy(sessionActive = true, loginDone = true) }
        return AuthResult.Ok(needsProfile = !s.profileDone)
    }

    suspend fun loginWithGoogle(google: GoogleAccount): AuthResult {
        val s = current()
        when {
            s.accountEmail.isBlank() -> {
                settings.update {
                    it.copy(
                        accountName = google.name, accountEmail = google.email.trim().lowercase(),
                        passwordSalt = "", passwordHash = "", googleLinked = true,
                        sessionActive = true, loginDone = true, profileDone = false,
                    )
                }
                return AuthResult.Ok(needsProfile = true)
            }
            !same(s.accountEmail, google.email) ->
                return AuthResult.Error("This phone is set up for ${s.accountEmail}. Sign in with that account, or reset it first.")
            !s.googleLinked ->
                return AuthResult.Error("${s.accountEmail} has a password here. Sign in with your password, then connect Google from Profile.")
            else -> {
                settings.update { it.copy(sessionActive = true, loginDone = true) }
                return AuthResult.Ok(needsProfile = !s.profileDone)
            }
        }
    }

    /** Connect Google to the signed-in account. The Google email must match the account email. */
    suspend fun linkGoogle(google: GoogleAccount): AuthResult {
        val s = current()
        if (!s.sessionActive || s.accountEmail.isBlank()) return AuthResult.Error("Sign in first.")
        if (!same(s.accountEmail, google.email)) {
            return AuthResult.Error("That Google account (${google.email}) doesn't match your email (${s.accountEmail}). Choose the Google account that uses ${s.accountEmail}.")
        }
        settings.update { it.copy(googleLinked = true) }
        return AuthResult.Ok(needsProfile = false)
    }

    /** Ends the session. The account, profile and payments stay on the phone. */
    suspend fun logout() {
        settings.update { it.copy(sessionActive = false, loginDone = false) }
    }

    /** "Continue without an account": use the app with no one signed in. */
    suspend fun continueWithoutAccount() {
        settings.update { it.copy(sessionActive = false, loginDone = true) }
    }

    /** Removes the account and profile from this phone. Payments, budgets and habits are kept. */
    suspend fun deleteAccount() {
        settings.update {
            it.copy(
                accountName = "", accountEmail = "", passwordSalt = "", passwordHash = "", googleLinked = false,
                sessionActive = false, loginDone = false, profileDone = false,
                birthDate = "", phone = "", city = "", monthlyIncomePaise = 0L,
            )
        }
    }
}
