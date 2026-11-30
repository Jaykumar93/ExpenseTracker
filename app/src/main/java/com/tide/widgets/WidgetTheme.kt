package com.tide.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceComposable
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle

/** Tide colours for widgets: day and night values match docs/DESIGN.md. */
internal object WidgetColors {
    val card = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF162526))
    val ink = ColorProvider(day = Color(0xFF14292B), night = Color(0xFFE6F1EF))
    val ink2 = ColorProvider(day = Color(0xFF3F5654), night = Color(0xFFB5C8C5))
    val ink3 = ColorProvider(day = Color(0xFF5A6E6C), night = Color(0xFF8FA6A3))
    val accent = ColorProvider(day = Color(0xFF2C7A73), night = Color(0xFF6CC4B7))
    val onAccent = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF07211E))
    val accentSoft = ColorProvider(day = Color(0xFFD6E9E5), night = Color(0xFF1D3A38))
    val water = ColorProvider(day = Color(0xFF7FC3B8), night = Color(0xFF3F9A8F))
    val warn = ColorProvider(day = Color(0xFF8E3F27), night = Color(0xFFF3A98F))
    val warnSoft = ColorProvider(day = Color(0xFFF6E3DA), night = Color(0xFF3B2219))
    val paper = ColorProvider(day = Color(0xFFF3F7F5), night = Color(0xFF0F1B1C))
}

internal object WidgetText {
    val meta = TextStyle(color = WidgetColors.ink3, fontSize = 13.sp)
    val body = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val bodyBold = TextStyle(color = WidgetColors.ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    val big = TextStyle(color = WidgetColors.ink, fontSize = 28.sp, fontWeight = FontWeight.Medium)
}

/**
 * A horizontal segmented bar. Glance has no percentage widths, so the bar is a row of equal segments.
 */
@Composable
@GlanceComposable
internal fun SegmentBar(progress: Float, over: Boolean, segments: Int = 16) {
    val filled = (progress.coerceIn(0f, 1f) * segments).let { f ->
        // Show at least one segment for any spending so a small amount is still visible.
        if (progress > 0f && f < 1f) 1 else f.toInt()
    }
    Row(modifier = GlanceModifier.fillMaxWidth().height(6.dp)) {
        for (i in 0 until segments) {
            Box(
                modifier = GlanceModifier
                    .defaultWeight()
                    .height(6.dp)
                    .background(if (i < filled) (if (over) WidgetColors.warn else WidgetColors.accent) else WidgetColors.accentSoft),
            ) {}
            if (i < segments - 1) Spacer(modifier = GlanceModifier.width(1.dp))
        }
    }
}

/**
 * A vertical water-level bar: the filled share is shown from the bottom, in the water colour.
 */
@Composable
@GlanceComposable
internal fun LevelBar(level: Float, modifier: GlanceModifier, segments: Int = 10) {
    val filled = (level.coerceIn(0f, 1f) * segments + 0.5f).toInt().coerceIn(0, segments)
    Column(modifier = modifier.cornerRadius(10.dp).background(WidgetColors.accentSoft)) {
        for (i in 0 until segments) {
            // Segments are listed top to bottom; the bottom `filled` ones carry water.
            val isWater = i >= segments - filled
            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(if (isWater) WidgetColors.water else WidgetColors.accentSoft),
            ) {}
        }
    }
}
