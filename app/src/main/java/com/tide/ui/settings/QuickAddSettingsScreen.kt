package com.tide.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.capture.Permissions
import com.tide.quickadd.QuickTriggerService
import com.tide.ui.common.tideScreen
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.Segmented
import com.tide.ui.design.SwitchRow
import com.tide.ui.design.Tide
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideIcon
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Alignment

/** All the ways to open the quick-add card from any app, in one place. */
@Composable
fun QuickAddSettingsScreen(onBack: () -> Unit, onOpenGestures: () -> Unit) {
    val vm: SettingsViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val c = Tide.colors
    val settings by vm.settings.collectAsStateWithLifecycle()
    var message by remember { mutableStateOf<String?>(null) }

    var tick by rememberSaveable { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val overlayOk = remember(tick) { Permissions.overlayGranted(ctx) }

    fun openSystem(intent: Intent) {
        try {
            ctx.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            message = "This screen isn't available on your phone. Open Settings, then Apps, then Tide."
        }
    }

    Box(Modifier.tideScreen()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TideTopBar("Quick add", onBack)

            Text(
                "Open a small card to add an expense by hand from any app. Each way shows the same card and gives a short vibration when it opens.",
                style = TideText.bodyStrong.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                color = c.ink2,
            )

            TideGroup {
                SwitchRow(
                    title = "Floating button",
                    subtitle = if (overlayOk) "A small button over other apps. Tap it to add an expense." else "Needs \"display over other apps\" first.",
                    checked = settings.bubbleEnabled && overlayOk,
                    onChange = { on ->
                        if (on && !overlayOk) {
                            openSystem(Permissions.overlaySettingsIntent(ctx))
                            message = "Allow Tide to display over other apps, then switch this on."
                        } else {
                            vm.update { s -> s.copy(bubbleEnabled = on) }
                            if (on) QuickTriggerService.start(ctx)
                        }
                    },
                )
                HairlineDivider()
                SwitchRow(
                    title = "Shake to add",
                    subtitle = "Shake the phone while it is unlocked.",
                    checked = settings.shakeEnabled,
                    onChange = { on ->
                        vm.update { s -> s.copy(shakeEnabled = on) }
                        if (on) QuickTriggerService.start(ctx)
                    },
                )
                if (settings.shakeEnabled) {
                    HairlineDivider()
                    Strength("Shake strength", settings.shakeSensitivity) { i -> vm.update { s -> s.copy(shakeSensitivity = i) } }
                }
                HairlineDivider()
                SwitchRow(
                    title = "Double tap on the back",
                    subtitle = "Experimental. Tap twice on the upper half or the centre of the back. Taps near the bottom edge and knocks while you walk are ignored.",
                    checked = settings.backTapEnabled,
                    onChange = { on ->
                        vm.update { s -> s.copy(backTapEnabled = on) }
                        if (on) QuickTriggerService.start(ctx)
                    },
                )
                if (settings.backTapEnabled) {
                    HairlineDivider()
                    Strength("Back tap strength", settings.backTapSensitivity) { i -> vm.update { s -> s.copy(backTapSensitivity = i) } }
                }
            }

            Text(
                "Shake and back tap use the motion sensor and a small notification that stays on. They only work while the phone is awake and unlocked.",
                style = TideText.meta, color = c.ink3,
            )

            TideGroup {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onOpenGestures).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    TideIcon("sliders", tint = c.ink2)
                    Column(Modifier.weight(1f)) {
                        Text("Tile and phone gestures", style = TideText.bodyStrong, color = c.ink)
                        Text("Quick Settings tile and options for your phone", style = TideText.meta, color = c.ink3)
                    }
                    TideIcon("chev", tint = c.ink3)
                }
            }

            message?.let { Text(it, style = TideText.meta, color = c.warn) }
        }
    }
}

@Composable
private fun Strength(title: String, level: Int, onChange: (Int) -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = TideText.bodyStrong, color = Tide.colors.ink)
        Segmented(listOf("Light", "Medium", "Hard"), level.coerceIn(0, 2), onChange)
    }
}
