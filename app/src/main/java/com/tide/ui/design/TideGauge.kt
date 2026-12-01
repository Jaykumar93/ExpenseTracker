package com.tide.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import kotlin.math.PI
import kotlin.math.sin

/**
 * The signature element: a circle whose water level is the share of today still left.
 *
 * @param level 0f..1f, how full the water is (left / dayBudget).
 * @param paceLevel 0f..1f, where the dashed pace line sits (1 minus the share of the day elapsed).
 */
@Composable
fun TideGauge(
    level: Float,
    paceLevel: Float,
    amountText: String,
    caption: String,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 232.dp,
) {
    val c = Tide.colors
    val reduce = rememberReduceMotion()
    val animated by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = tween(if (reduce) 1 else 1100),
        label = "tideLevel",
    )
    val transition = rememberInfiniteTransition(label = "waves")
    val phase1 by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(if (reduce) 100_000 else 9000, easing = LinearEasing), RepeatMode.Restart), label = "w1",
    )
    val phase2 by transition.animateFloat(
        1f, 0f, infiniteRepeatable(tween(if (reduce) 100_000 else 6000, easing = LinearEasing), RepeatMode.Restart), label = "w2",
    )
    val p1 = if (reduce) 0f else phase1
    val p2 = if (reduce) 0f else phase2

    Box(modifier.size(size).semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val r = w / 2f - 2f
            val center = Offset(w / 2f, w / 2f)
            val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(center, r)) }
            val top = 8f * (w / 220f)
            val span = (w - 2 * top)
            val waterTop = top + span * (1f - animated)
            val amp = 3.2f * (w / 220f)

            fun wave(phase: Float, offsetY: Float): Path {
                val path = Path()
                val period = w / 2f
                var x = 0f
                path.moveTo(0f, waterTop + offsetY)
                while (x <= w) {
                    val y = waterTop + offsetY + amp * sin((x / period + phase) * 2 * PI).toFloat()
                    path.lineTo(x, y)
                    x += 4f
                }
                path.lineTo(w, w); path.lineTo(0f, w); path.close()
                return path
            }

            clipPath(circle) {
                drawPath(wave(p2, 2f * (w / 220f)), c.water2, alpha = 0.45f)
                drawPath(wave(p1, 0f), c.water, alpha = 0.55f)
                val paceY = top + span * (1f - paceLevel.coerceIn(0f, 1f))
                drawLine(
                    c.ink.copy(alpha = 0.55f), Offset(0f, paceY), Offset(w, paceY),
                    strokeWidth = 1.25f * (w / 220f),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
                )
            }
            drawCircle(c.line, radius = r, center = center, style = Stroke(width = 1.5f * (w / 220f)))
        }
        // Keep the words inside the circle: a fixed inner width, and a smaller amount as it gets longer.
        // Measure the real text and scale it down until it fits, so any amount stays whole inside the circle.
        val measurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val innerWidth = size * 0.66f
        val availPx = with(density) { innerWidth.toPx() }
        val amountSize = remember(amountText, availPx) {
            val base = TideText.money56
            val natural = measurer.measure(amountText, base, maxLines = 1, softWrap = false).size.width.coerceAtLeast(1)
            (base.fontSize.value * minOf(1f, availPx * 0.96f / natural)).coerceAtLeast(12f)
        }
        Column(
            Modifier.width(innerWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                amountText,
                style = TideText.money56.copy(fontSize = amountSize.sp),
                color = c.ink, textAlign = TextAlign.Center, maxLines = 1, softWrap = false,
            )
            Text(caption, style = TideText.bodyText, color = c.ink2, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Suppress("unused")
private val unusedSize = Size.Zero
