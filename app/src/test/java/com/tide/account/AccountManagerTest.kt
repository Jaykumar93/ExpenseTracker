package com.tide.account

import com.tide.domain.model.Settings
import com.tide.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeSettings : SettingsRepository {
    val state = MutableStateFlow(Settings())
    override val settings: Flow<Settings> = state
    override suspend fun update(transform: (Settings) -> Settings) {
        state.value = transform(state.value)
    }
}

class AccountManagerTest {
    private val repo = FakeSettings()
    private val accounts = AccountManager(repo)
    private val google = GoogleAccount("Jay", "jay@example.com")

    private fun ok(r: AuthResult) = r is AuthResult.Ok
    private fun error(r: AuthResult) = (r as AuthResult.Error).message

    @Test fun registerStoresAHashNotThePassword() = runBlocking {
        assertTrue(ok(accounts.register("Jay", "Jay@Example.com", "secret123")))
        val s = repo.state.value
        assertEquals("jay@example.com", s.accountEmail)
        assertTrue(s.passwordHash.isNotBlank())
        assertFalse(s.passwordHash.contains("secret123"))
        assertTrue(s.sessionActive)
    }

    @Test fun registerRejectsWeakInput() = runBlocking {
        assertTrue(error(accounts.register("", "jay@example.com", "secret123")).isNotBlank())
        assertTrue(error(accounts.register("Jay", "not-an-email", "secret123")).contains("email", ignoreCase = true))
        assertTrue(error(accounts.register("Jay", "jay@example.com", "short1")).contains("8"))
        assertTrue(error(accounts.register("Jay", "jay@example.com", "onlyletters")).contains("numbers"))
    }

    @Test fun onlyOneAccountPerPhone() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        assertTrue(error(accounts.register("Other", "other@example.com", "secret123")).contains("already has an account"))
    }

    @Test fun loginChecksEmailAndPassword() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        accounts.logout()
        assertFalse(repo.state.value.sessionActive)
        assertEquals("Wrong password. Try again.", error(accounts.login("jay@example.com", "wrongpass1")))
        assertTrue(error(accounts.login("other@example.com", "secret123")).contains("doesn't match"))
        assertTrue(ok(accounts.login("JAY@example.com", "secret123")))
        assertTrue(repo.state.value.sessionActive)
    }

    @Test fun googleCannotBeConnectedWithADifferentEmail() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        assertTrue(error(accounts.linkGoogle(GoogleAccount("Sam", "sam@example.com"))).contains("doesn't match"))
        assertFalse(repo.state.value.googleLinked)
    }

    @Test fun googleCanBeConnectedWithTheSameEmailThenSignsIn() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        assertTrue(ok(accounts.linkGoogle(GoogleAccount("Jay", "JAY@example.com"))))
        assertTrue(repo.state.value.googleLinked)
        accounts.logout()
        assertTrue(ok(accounts.loginWithGoogle(google)))
        assertTrue(repo.state.value.sessionActive)
    }

    @Test fun googleSignInNeedsConnectingFirstWhenThereIsAPassword() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        accounts.logout()
        assertTrue(error(accounts.loginWithGoogle(google)).contains("connect Google"))
        assertFalse(repo.state.value.sessionActive)
    }

    @Test fun googleCreatesTheAccountOnAFreshPhoneAndPasswordLoginIsRefused() = runBlocking {
        assertTrue(ok(accounts.loginWithGoogle(google)))
        assertTrue(repo.state.value.googleLinked)
        accounts.logout()
        assertTrue(error(accounts.login("jay@example.com", "secret123")).contains("Google"))
    }

    @Test fun googleForAnotherEmailIsRefusedWhenAnAccountExists() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        assertTrue(error(accounts.loginWithGoogle(GoogleAccount("Sam", "sam@example.com"))).contains("set up for"))
    }

    @Test fun logoutKeepsTheAccountAndDeleteRemovesIt() = runBlocking {
        accounts.register("Jay", "jay@example.com", "secret123")
        accounts.logout()
        assertEquals("jay@example.com", repo.state.value.accountEmail)
        accounts.deleteAccount()
        assertEquals("", repo.state.value.accountEmail)
        assertEquals("", repo.state.value.passwordHash)
        assertTrue(ok(accounts.register("New", "new@example.com", "secret123")))
    }

    @Test fun hasherRoundTrips() {
        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash("secret123", salt)
        assertTrue(PasswordHasher.verify("secret123", salt, hash))
        assertFalse(PasswordHasher.verify("secret124", salt, hash))
        assertFalse(PasswordHasher.hash("secret123", PasswordHasher.newSalt()) == hash)
    }
}
