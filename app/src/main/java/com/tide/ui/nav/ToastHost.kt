package com.tide.ui.nav

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tide.ui.design.Tide
import com.tide.ui.design.TideText
import kotlinx.coroutines.delay

/** Call `LocalToast.current("message")` anywhere under [ToastHost] to show a short message. */
val LocalToast = staticCompositionLocalOf<(String) -> Unit> { { } }

@Composable
fun ToastHost(content: @Composable () -> Unit) {
    var message by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var token by remember { mutableIntStateOf(0) }
    val show: (String) -> Unit = remember {
        { m ->
            message = m
            visible = true
            token++
        }
    }
    LaunchedEffect(token) {
        if (token > 0) {
            delay(3600)
            visible = false
        }
    }
    val c = Tide.colors
    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalToast provides show) { content() }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 104.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(16.dp)).background(c.ink).padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(message, style = TideText.bodyStrong, color = c.paper)
            }
        }
    }
}
