package com.tide.security

import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tide.ui.design.CtaButton
import com.tide.ui.design.Tide
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText

private const val GRACE_MS = 30_000L
/** If the setting arrives from storage just after launch, still treat it as a cold start and lock. */
private const val COLD_START_WINDOW_MS = 2_500L

/**
 * Optional app lock. Locks on a cold start and again after the app has been in the background for
 * more than 30 seconds. Uses BiometricPrompt with the device screen lock as a fallback. If the phone
 * has no screen lock or biometrics set up, or the prompt cannot be shown, the app stays unlocked
 * rather than trapping the user.
 */
@Composable
fun AppLockGate(enabled: Boolean, activity: FragmentActivity, content: @Composable () -> Unit) {
    var locked by rememberSaveable { mutableStateOf(enabled) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var notice by remember { mutableStateOf<String?>(null) }
    var prompting by remember { mutableStateOf(false) }
    val createdAt = remember { SystemClock.elapsedRealtime() }
    var wasEnabled by remember { mutableStateOf(enabled) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Track time in the background.
    DisposableEffect(lifecycle, enabled) {
        var stoppedAt = 0L
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> stoppedAt = SystemClock.elapsedRealtime()
                Lifecycle.Event.ON_START -> {
                    if (enabled && stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > GRACE_MS) {
                        locked = true
                    }
                    stoppedAt = 0L
                    resumeTick++
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    // React to the setting changing.
    LaunchedEffect(enabled) {
        if (!enabled) {
            locked = false
        } else if (!wasEnabled && SystemClock.elapsedRealtime() - createdAt < COLD_START_WINDOW_MS) {
            locked = true
        }
        wasEnabled = enabled
    }

    // Ask for authentication whenever we are locked and in the foreground.
    LaunchedEffect(locked, resumeTick) {
        if (locked && !prompting && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            prompting = true
            authenticate(
                activity = activity,
                onSuccess = { locked = false; notice = null; prompting = false },
                onNoLockAvailable = { locked = false; notice = null; prompting = false },
                onDismissed = { message -> notice = message; prompting = false },
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Content stays composed (so navigation state is kept) but is hidden from TalkBack while locked.
        Box(if (locked) Modifier.fillMaxSize().clearAndSetSemantics { } else Modifier.fillMaxSize()) {
            content()
        }
        if (locked) {
            LockScreen(notice = notice, busy = prompting, onUnlock = { resumeTick++ })
        }
    }
}

@Composable
private fun LockScreen(notice: String?, busy: Boolean, onUnlock: () -> Unit) {
    val c = Tide.colors
    Box(
        Modifier.fillMaxSize().background(c.paper)
            // Swallow touches so nothing underneath can be tapped while locked.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(72.dp).background(c.accentSoft, androidx.compose.foundation.shape.RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                TideIcon("lock", tint = c.accent, size = 28.dp)
            }
            Text("Tide is locked", style = TideText.subTitle, color = c.ink, textAlign = TextAlign.Center)
            Text(
                notice ?: "Unlock to see your spending.",
                style = TideText.bodyText, color = c.ink2, textAlign = TextAlign.Center,
            )
            CtaButton(text = if (busy) "Waiting…" else "Unlock", onClick = onUnlock, icon = "lock", height = 56.dp)
        }
    }
}

private fun authenticate(
    activity: FragmentActivity,
    onSuccess: () -> Unit,
    onNoLockAvailable: () -> Unit,
    onDismissed: (String) -> Unit,
) {
    // Strong biometrics or the screen lock need Android 11 (API 30). Before that, use any enrolled biometric.
    val modern = Build.VERSION.SDK_INT >= 30
    val authenticators = if (modern) BIOMETRIC_STRONG or DEVICE_CREDENTIAL else BIOMETRIC_WEAK

    val status = try {
        BiometricManager.from(activity).canAuthenticate(authenticators)
    } catch (_: Throwable) {
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE
    }
    if (status != BiometricManager.BIOMETRIC_SUCCESS) {
        // No screen lock or biometrics set up (or hardware unavailable): do not trap the user outside.
        onNoLockAvailable()
        return
    }

    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                errorCode == BiometricPrompt.ERROR_CANCELED
            onDismissed(if (cancelled) "Unlock to see your spending." else errString.toString())
        }
    }

    try {
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Tide")
            .setSubtitle("Confirm it is you to see your spending")
            .setAllowedAuthenticators(authenticators)
            .apply { if (!modern) setNegativeButtonText("Cancel") }
            .build()
        prompt.authenticate(info)
    } catch (_: Throwable) {
        onNoLockAvailable()
    }
}
