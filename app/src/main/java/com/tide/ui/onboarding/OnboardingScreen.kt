package com.tide.ui.onboarding

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import com.tide.capture.CaptureActions
import com.tide.capture.Permissions
import com.tide.domain.repo.SettingsRepository
import com.tide.ui.common.TideToast
import com.tide.ui.common.tideScreen
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.Pill
import com.tide.ui.design.Tide
import com.tide.ui.design.TideChip
import com.tide.ui.design.TideGauge
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.HairlineDivider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val actions: CaptureActions,
) : ViewModel() {
    fun setSmsEnabled(enabled: Boolean) {
        viewModelScope.launch { settings.update { it.copy(smsEnabled = enabled) } }
    }

    fun setNotificationAccess(enabled: Boolean) {
        viewModelScope.launch { settings.update { it.copy(notificationAccessEnabled = enabled) } }
    }

    fun finish(onDone: () -> Unit) {
        viewModelScope.launch {
            settings.update { it.copy(onboardingDone = true) }
            onDone()
        }
    }

    fun testPayment() {
        actions.fireTestPayment()
    }
}

private enum class Perm { SMS, LISTENER, OVERLAY, BATTERY }

private class PermInfo(val perm: Perm, val icon: String, val title: String, val detail: String, val reassurance: String)

private val PERMS = listOf(
    PermInfo(Perm.SMS, "msg", "Read payment SMS", "Only bank and UPI messages.", "Personal chats and one-time codes are ignored."),
    PermInfo(Perm.LISTENER, "bell", "Notification access", "Catches UPI app alerts too.", "Message previews and social alerts are ignored."),
    PermInfo(Perm.OVERLAY, "layers", "Quick pop-up", "Shows the tag card over other apps.", "Fades away by itself if you ignore it."),
    PermInfo(Perm.BATTERY, "battery", "Keep running", "Stops the phone pausing capture.", "Uses very little battery."),
)

/**
 * Three calm steps: welcome, optional permissions, ready.
 * Every permission is optional. Manual entry is offered on every step, and skipping marks onboarding as done.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val vm: OnboardingViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val c = Tide.colors
    var step by rememberSaveable { mutableIntStateOf(0) }
    var tick by rememberSaveable { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    BackHandler(enabled = step > 0) { step -= 1 }

    val smsOk = remember(tick) { Permissions.smsGranted(ctx) }
    val listenerOk = remember(tick) { Permissions.listenerEnabled(ctx) }
    val overlayOk = remember(tick) { Permissions.overlayGranted(ctx) }
    val batteryOk = remember(tick) { Permissions.batteryUnrestricted(ctx) }
    fun isOn(p: Perm) = when (p) {
        Perm.SMS -> smsOk
        Perm.LISTENER -> listenerOk
        Perm.OVERLAY -> overlayOk
        Perm.BATTERY -> batteryOk
    }
    val onCount = PERMS.count { isOn(it.perm) }

    fun openSystem(intent: Intent) {
        try {
            ctx.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            message = "This screen isn't available on your phone. You can set it up later in Settings."
        }
    }

    val smsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        tick++
        val granted = Permissions.smsGranted(ctx)
        vm.setSmsEnabled(granted)
        if (!granted) message = "No problem. You can add expenses by hand."
    }

    fun request(p: Perm) {
        when (p) {
            Perm.SMS -> {
                val perms = mutableListOf(android.Manifest.permission.RECEIVE_SMS, android.Manifest.permission.READ_SMS)
                if (Build.VERSION.SDK_INT >= 33) perms += android.Manifest.permission.POST_NOTIFICATIONS
                smsLauncher.launch(perms.toTypedArray())
            }
            Perm.LISTENER -> {
                vm.setNotificationAccess(true)
                openSystem(Permissions.listenerSettingsIntent())
            }
            Perm.OVERLAY -> openSystem(Permissions.overlaySettingsIntent(ctx))
            Perm.BATTERY -> openSystem(Permissions.batterySettingsIntent(ctx))
        }
    }

    Box(Modifier.tideScreen()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (step) {
                0 -> {
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        TideGauge(
                            level = 0.62f, paceLevel = 0.6f,
                            amountText = "₹1,048", caption = "left today",
                            description = "A circle of water showing how much of today is left",
                            size = 200.dp,
                        )
                    }
                    Text(
                        "Know where your money goes, without typing it in.",
                        style = TideText.screenTitle, color = c.ink,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Benefit("msg", "Notices payments on its own")
                        Benefit("spark", "Learns your routine, so tagging gets faster")
                        Benefit("shield", "Stays on your phone")
                    }
                    Spacer(Modifier.height(4.dp))
                    Dots(step)
                    CtaButton("Get started", onClick = { step = 1 }, modifier = Modifier.fillMaxWidth(), height = 56.dp)
                    GhostButton(
                        "Add expenses by hand",
                        onClick = { vm.finish(onFinish) },
                        modifier = Modifier.fillMaxWidth(), height = 56.dp,
                    )
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Let it notice payments", style = TideText.screenTitle, color = c.ink)
                        Text(
                            "Every step is optional. You can add expenses by hand at any time.",
                            style = TideText.bodyText, color = c.ink2,
                        )
                    }
                    TideGroup {
                        PERMS.forEachIndexed { i, p ->
                            if (i > 0) HairlineDivider()
                            PermissionRow(p, on = isOn(p.perm), onAllow = { request(p.perm) })
                        }
                    }
                    Text(
                        "$onCount of ${PERMS.size} turned on",
                        style = TideText.bodyText, color = c.ink3,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    Dots(step)
                    CtaButton("Continue", onClick = { step = 2 }, modifier = Modifier.fillMaxWidth(), height = 56.dp)
                    GhostButton(
                        "Add manually instead",
                        onClick = { vm.finish(onFinish) },
                        modifier = Modifier.fillMaxWidth(), height = 56.dp,
                    )
                }

                else -> {
                    Spacer(Modifier.height(32.dp))
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Box(
                            Modifier.size(72.dp).clip(CircleShape).background(c.accentSoft),
                            contentAlignment = Alignment.Center,
                        ) { TideIcon("check", tint = c.accent, size = 32.dp) }
                        Text("You're set", style = TideText.screenTitle, color = c.ink)
                        Text(
                            (if (onCount > 0) "$onCount of ${PERMS.size} permissions are on." else "No permissions are on yet.") +
                                " Try a test payment to see the pop-up.",
                            style = TideText.bodyText, color = c.ink2, textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Dots(step)
                    CtaButton(
                        "Try a test payment",
                        onClick = { vm.testPayment(); message = "Sent a test payment" },
                        modifier = Modifier.fillMaxWidth(), height = 56.dp,
                    )
                    GhostButton("Go to Home", onClick = { vm.finish(onFinish) }, modifier = Modifier.fillMaxWidth(), height = 56.dp)
                }
            }
        }
        TideToast(message) { message = null }
    }
}

@Composable
private fun Benefit(icon: String, text: String) {
    val c = Tide.colors
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(32.dp).clip(Pill).background(c.accentSoft),
            contentAlignment = Alignment.Center,
        ) { TideIcon(icon, tint = c.accent, size = 18.dp) }
        Text(text, style = TideText.bodyText, color = c.ink2)
    }
}

@Composable
private fun PermissionRow(p: PermInfo, on: Boolean, onAllow: () -> Unit) {
    val c = Tide.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(Pill).background(c.accentSoft),
            contentAlignment = Alignment.Center,
        ) { TideIcon(p.icon, tint = c.accent, size = 18.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(p.title, style = TideText.bodyStrong, color = c.ink)
            Text(p.detail, style = TideText.meta, color = c.ink3)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TideIcon("shield", tint = c.accent, size = 16.dp)
                Text(p.reassurance, style = TideText.meta, color = c.accent)
            }
        }
        TideChip(
            text = if (on) "On" else "Allow",
            selected = on,
            onClick = onAllow,
            icon = if (on) "check" else null,
        )
    }
}

@Composable
private fun Dots(step: Int) {
    val c = Tide.colors
    Row(
        Modifier.fillMaxWidth().semantics { contentDescription = "Step ${step + 1} of 3" },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        (0..2).forEach { i ->
            Box(
                Modifier.height(8.dp).width(if (i == step) 24.dp else 8.dp).clip(Pill)
                    .background(if (i == step) c.accent else c.line),
            )
        }
    }
}
