package com.tide.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
                Box(
                    Modifier.fillMaxSize().background(Color(0x66000000))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    QuickAddCard(
                        onSave = { rupees, category, note, people, spread -> QuickAdd.save(this@QuickAddActivity, rupees, category, note, people, spread); finish() },
                        onClose = { finish() },
                        modifier = Modifier.navigationBarsPadding().padding(12.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
                    )
                }
            }
        }
    }
}
