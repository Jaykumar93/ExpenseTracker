package com.tide.ui

import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.tide.ui.design.cardTransition
import com.tide.ui.design.TideMotion
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.activity.compose.BackHandler
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tide.quickadd.QuickAdd
import com.tide.ui.capture.QuickAddCard
import com.tide.ui.design.TideTheme

/**
 * Translucent screen that shows the quick-add card over whatever was open. Used by the Quick Settings
 * tile, the launcher entry that phone gesture settings can pick, and as the fallback when the overlay
 * permission is off. Tapping outside the card closes it.
 */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) QuickAdd.haptic(this)
        setContent {
            TideTheme {
                // A tap outside closes it only while nothing is typed, so a stray tap never throws an entry away.
                var dirty by remember { mutableStateOf(false) }
                var closing by remember { mutableStateOf(false) }
                var shown by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                LaunchedEffect(Unit) { shown = true }
                val scrim by animateFloatAsState(
                    if (shown && !closing) 0.4f else 0f,
                    tween(if (closing) TideMotion.CloseMs else TideMotion.Standard, easing = if (closing) TideMotion.In else TideMotion.Out),
                    label = "scrim",
                )
                fun close(afterClose: () -> Unit = {}) {
                    if (closing) return
                    closing = true
                    scope.launch {
                        delay(TideMotion.CloseMs.toLong())
                        afterClose()
                        finish()
                        overridePendingTransition(0, 0)
                    }
                }
                BackHandler { close() }
                Box(
                    Modifier.fillMaxSize().background(Color.Black.copy(alpha = scrim))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (!dirty) close() },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    QuickAddCard(
                        onSave = { rupees, category, note, people, spread ->
                            QuickAdd.save(this@QuickAddActivity, rupees, category, note, people, spread)
                            close()
                        },
                        onClose = { close() },
                        onDirty = { dirty = it },
                        modifier = Modifier.cardTransition(closing).statusBarsPadding().imePadding().navigationBarsPadding().padding(12.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                    )
                }
            }
        }
    }
}
