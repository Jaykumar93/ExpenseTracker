package com.tide.account

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.tide.BuildConfig

/** Who signed in. Kept on the phone only; there is no server to verify it. */
data class GoogleAccount(val name: String, val email: String)

sealed interface SignInResult {
    data class Success(val account: GoogleAccount) : SignInResult
    /** The user closed the Google sheet. Not an error. */
    data object Cancelled : SignInResult
    data class Failed(val message: String) : SignInResult
}

/**
 * Google sign-in through Credential Manager. Needs a Web client ID from the Google Cloud console in
 * `local.properties` as `googleWebClientId` (see docs/GOOGLE_SIGNIN.md). Without it, [isConfigured] is false.
 */
object GoogleSignIn {
    val isConfigured: Boolean get() = BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()

    /** [activityContext] must be an Activity, because Google shows its account sheet over it. */
    suspend fun signIn(activityContext: Context): SignInResult {
        if (!isConfigured) return SignInResult.Failed("Google sign-in isn't set up yet.")
        return try {
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val google = GoogleIdTokenCredential.createFrom(cred.data)
                SignInResult.Success(GoogleAccount(name = google.displayName.orEmpty(), email = google.id))
            } else {
                SignInResult.Failed("Couldn't read the Google account.")
            }
        } catch (_: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (_: NoCredentialException) {
            SignInResult.Failed("No Google account found on this phone. Add one in Settings, then try again.")
        } catch (e: GetCredentialException) {
            SignInResult.Failed("Couldn't sign in. Check your internet and the Google setup, then try again.")
        }
    }
}
