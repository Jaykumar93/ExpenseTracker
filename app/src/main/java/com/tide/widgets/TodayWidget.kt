package com.tide.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceComposable
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.tide.domain.model.Money

/** About 2x2: how much of today is left, a small water level, the pace, and a plus button. */
class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetData.load(context)
        provideContent { TodayContent(context, snapshot) }
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

@Composable
@GlanceComposable
private fun TodayContent(context: Context, snap: WidgetSnapshot) {
    val amount = if (snap.available) Money.format(snap.leftPaise) else "—"
    val statusColor = if (snap.over) WidgetColors.warn else WidgetColors.accent
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.card)
            .cornerRadius(24.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(WidgetIntents.openApp(context)))
            .semantics { contentDescription = "Tide. $amount left today. ${snap.paceText}." },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LevelBar(level = snap.level, modifier = GlanceModifier.width(18.dp).fillMaxHeight())
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Left today", style = WidgetText.meta)
            Text(text = amount, style = WidgetText.big, maxLines = 1)
            Text(
                text = snap.paceText,
                style = TextStyle(color = statusColor, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                maxLines = 2,
            )
        }
        Box(
            modifier = GlanceModifier
                .size(44.dp)
                .cornerRadius(22.dp)
                .background(WidgetColors.accent)
                .clickable(actionStartActivity(WidgetIntents.addExpense(context)))
                .semantics { contentDescription = "Add expense" },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+",
                style = TextStyle(color = WidgetColors.onAccent, fontSize = 22.sp, fontWeight = FontWeight.Bold),
            )
        }
    }
}
