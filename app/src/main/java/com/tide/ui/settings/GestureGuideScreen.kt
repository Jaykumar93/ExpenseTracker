package com.tide.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tide.ui.common.tideScreen
import com.tide.ui.design.CtaButton
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.Tide
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar

/** What the phone-specific part of the guide says, chosen by who made the phone. */
private data class DeviceGuide(val title: String, val steps: List<String>, val buttonLabel: String, val intent: (Context) -> Intent?)

private fun settingsIntent(): Intent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private fun launchIntent(ctx: Context, pkg: String): Intent? =
    ctx.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

private fun guideFor(manufacturer: String): DeviceGuide {
    val m = manufacturer.lowercase()
    return when {
        "motorola" in m || "lenovo" in m -> DeviceGuide(
            title = "Motorola",
            steps = listOf(
                "Moto gestures (chop, twist, three-finger screenshot) are built in by Motorola and can't start other apps, so Tide can't hook into them.",
                "Use Shake to add or the floating button above. They work the same way from any app.",
                "If your phone lets you pick an app for the power button or another key, choose \"Tide quick add\". Look under Settings, System, Gestures.",
            ),
            buttonLabel = "Open Moto app",
            intent = { ctx -> launchIntent(ctx, "com.motorola.moto") ?: settingsIntent() },
        )
        "samsung" in m -> DeviceGuide(
            title = "Samsung",
            steps = listOf(
                "Settings, Advanced features, Side button.",
                "Under Double press, choose Open app, then pick \"Tide quick add\".",
                "Shake to add and the floating button also work.",
            ),
            buttonLabel = "Open Settings",
            intent = { settingsIntent() },
        )
        "google" in m -> DeviceGuide(
            title = "Pixel",
            steps = listOf(
                "Settings, System, Gestures, Quick Tap.",
                "Turn on Use Quick Tap, then under Open app choose \"Tide quick add\".",
                "Double-tap the back of the phone from any screen to open the card.",
            ),
            buttonLabel = "Open Settings",
            intent = { settingsIntent() },
        )
        else -> DeviceGuide(
            title = "Your phone",
            steps = listOf(
                "Many phones let you pick an app for a gesture or key (a back tap, the side key or the power button). Look in Settings under Gestures or Advanced features.",
                "Where the list asks for an app, choose \"Tide quick add\".",
                "If your phone has no such option, Shake to add and the floating button work on any phone.",
            ),
            buttonLabel = "Open Settings",
            intent = { settingsIntent() },
        )
    }
}

@Composable
fun GestureGuideScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = Tide.colors
    val device = remember { "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}" }
    val guide = remember { guideFor(Build.MANUFACTURER) }
    var message by remember { mutableStateOf<String?>(null) }

    fun open(intent: Intent?) {
        try {
            if (intent != null) ctx.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            message = "That screen isn't available. Open Settings and look for Gestures."
        }
    }

    Box(Modifier.tideScreen()) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            TideTopBar("Phone gestures", onBack)

            Text(
                "Open the quick-add card from any app. Each way below shows the same card.",
                style = TideText.bodyStrong.copy(fontWeight = FontWeight.Normal), color = c.ink2,
            )

            Label("Works on any phone")
            TideGroup {
                Info("Quick Settings tile", "Swipe down twice, tap the pencil, then drag the \"Add expense\" tile into your panel. One swipe and a tap opens the card.")
                HairlineDivider()
                Info("Floating button", "Turn it on in Settings, Quick add. Needs \"display over other apps\". Drag it anywhere; tap it to add.")
                HairlineDivider()
                Info("Shake to add", "Turn it on in Settings, Quick add. Works while the phone is awake and unlocked.")
                HairlineDivider()
                Info("Double tap on the back", "Turn it on in Settings, Quick add. Experimental: it reads the motion sensor, so a knock on a table can set it off.")
            }

            Label("On $device")
            TideGroup {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(guide.title, style = TideText.bodyStrong, color = c.ink)
                    guide.steps.forEach { Text(it, style = TideText.bodyStrong.copy(fontWeight = FontWeight.Normal), color = c.ink2) }
                    CtaButton(guide.buttonLabel, onClick = { open(guide.intent(ctx)) }, modifier = Modifier.fillMaxWidth(), height = 52.dp)
                }
            }

            Text(
                "Tide can't see your phone's own gesture list, so it shows the steps for the brand it finds. " +
                    "\"Tide quick add\" is listed as its own app so any gesture that can open an app can pick it.",
                style = TideText.meta, color = c.ink3,
            )
            message?.let { Text(it, style = TideText.meta, color = c.warn) }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = TideText.meta.copy(fontWeight = FontWeight.SemiBold), color = Tide.colors.ink3, modifier = Modifier.padding(start = 8.dp))
}

@Composable
private fun Info(title: String, body: String) {
    val c = Tide.colors
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = TideText.bodyStrong, color = c.ink)
        Text(body, style = TideText.bodyStrong.copy(fontWeight = FontWeight.Normal), color = c.ink2)
    }
}
