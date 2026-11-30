package com.tide.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tide.security.AppLockGate
import com.tide.ui.design.TideTheme
import com.tide.ui.nav.AppViewModel
import com.tide.ui.nav.TideRoot
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity. Extends FragmentActivity (not AppCompat) so BiometricPrompt works
 * while the theme stays a plain platform theme.
 */
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    /** The intent still waiting to be acted on (widget, tile, shortcut or notification). */
    private var pendingIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Only act on the launch intent once. After a rotation the same intent must not replay.
        if (savedInstanceState == null) pendingIntent = intent
        setContent {
            val app: AppViewModel = hiltViewModel()
            val settings by app.settings.collectAsStateWithLifecycle()
            TideTheme {
                AppLockGate(enabled = settings?.appLock == true, activity = this) {
                    TideRoot(
                        settings = settings,
                        pendingIntent = pendingIntent,
                        onIntentHandled = { pendingIntent = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntent = intent
    }
}
