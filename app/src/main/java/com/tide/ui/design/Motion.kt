package com.tide.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Motion rules for Tide, kept in one place so every screen moves the same way.
 * - Press feedback is 100 to 150 ms. Toggles and chips 150 to 250 ms. Screens and cards about 260 ms.
 * - Things arriving ease out (fast start, soft landing). Nothing blocks a tap while it moves.
 * - Everything becomes near instant when the system animation scale is off (see [rememberReduceMotion]).
 */
object TideMotion {
    /** Entering: fast at the start, soft landing. */
    val Out = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    /** Leaving: starts slowly, ends quickly. */
    val In = CubicBezierEasing(0.55f, 0f, 1f, 0.45f)

    const val Micro = 140
    const val CloseMs = 180
    const val Standard = 260
    const val Slow = 600
}

/** Shrinks the element a little while it is pressed, with a quick spring back. Put it first in the chain. */
@Composable
fun Modifier.pressScale(source: InteractionSource, pressedScale: Float = 0.97f): Modifier {
    val reduce = rememberReduceMotion()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
        label = "pressScale",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * Fades and lifts the element in the first time it is shown, [index] x 50 ms after the screen opens.
 * The state is saved, so scrolling back or returning to the screen does not replay it.
 */
@Composable
fun Modifier.enterOnce(index: Int = 0): Modifier {
    val reduce = rememberReduceMotion()
    var shown by rememberSaveable { mutableStateOf(reduce) }
    LaunchedEffect(Unit) {
        if (!shown) {
            delay(index * 50L)
            shown = true
        }
    }
    val t by animateFloatAsState(if (shown) 1f else 0f, tween(TideMotion.Standard, easing = TideMotion.Out), label = "enterOnce")
    val lift = with(LocalDensity.current) { 14.dp.toPx() }
    return this.graphicsLayer { alpha = t; translationY = (1f - t) * lift }
}

/**
 * Open and close motion for the quick-add and capture cards. Opening is a soft spring: the card rises from the
 * bottom edge, grows from 96% to full size and fades in a little faster than it moves. Closing ([closing] true)
 * is a short ease-in that drops it back down. Pass [closing] and finish the window after about
 * [TideMotion.CloseMs].
 */
@Composable
fun Modifier.cardTransition(closing: Boolean = false): Modifier {
    val reduce = rememberReduceMotion()
    var shown by remember { mutableStateOf(reduce) }
    LaunchedEffect(Unit) { shown = true }
    val visible = shown && !closing
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = when {
            reduce -> tween(1)
            visible -> spring(dampingRatio = 0.82f, stiffness = 420f)
            else -> tween(TideMotion.CloseMs, easing = TideMotion.In)
        },
        label = "cardTransition",
    )
    val lift = with(LocalDensity.current) { 56.dp.toPx() }
    return this.graphicsLayer {
        val p = progress
        alpha = (p * 1.6f).coerceIn(0f, 1f)
        translationY = (1f - p) * lift
        val scale = 0.96f + 0.04f * p
        scaleX = scale
        scaleY = scale
        transformOrigin = TransformOrigin(0.5f, 1f)
    }
}

/**
 * Counts an amount (in paise) up or down to [target]. The first time it runs it counts up from zero.
 * The last frame is exactly [target], so the number on screen is never off by a paisa.
 */
@Composable
fun animateMoneyAsState(target: Long): Long {
    val reduce = rememberReduceMotion()
    var base by remember { mutableLongStateOf(if (reduce) target else 0L) }
    var goal by remember { mutableLongStateOf(base) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (reduce) {
            base = target; goal = target
            return@LaunchedEffect
        }
        base += ((goal - base) * progress.value.toDouble()).toLong()
        goal = target
        progress.snapTo(0f)
        progress.animateTo(1f, tween(TideMotion.Slow + 100, easing = TideMotion.Out))
    }
    return base + ((goal - base) * progress.value.toDouble()).toLong()
}
