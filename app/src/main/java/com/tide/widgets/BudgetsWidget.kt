package com.tide.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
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
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.compose.ui.unit.sp
import com.tide.domain.model.Money

/** About 4x2: the three categories closest to their limit, each with a bar. */
class BudgetsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetData.load(context)
        provideContent { BudgetsContent(context, snapshot) }
    }
}

class BudgetsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BudgetsWidget()
}

@Composable
@GlanceComposable
private fun BudgetsContent(context: Context, snap: WidgetSnapshot) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.card)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(WidgetIntents.budgets(context)))
            .semantics { contentDescription = "Tide budgets" },
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Text(text = "Budgets", style = WidgetText.bodyBold, modifier = GlanceModifier.defaultWeight())
            if (snap.monthLabel.isNotEmpty()) Text(text = snap.monthLabel, style = WidgetText.meta)
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (snap.categories.isEmpty()) {
            Text(
                text = if (snap.available) "No limits yet. Tap to set one." else "Open Tide to get started.",
                style = WidgetText.meta,
            )
        } else {
            snap.categories.forEach { bar ->
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(text = bar.name, style = WidgetText.body, modifier = GlanceModifier.defaultWeight(), maxLines = 1)
                    Text(
                        text = Money.format(bar.spentPaise),
                        style = TextStyle(
                            color = if (bar.over) WidgetColors.warn else WidgetColors.ink2,
                            fontSize = 13.sp,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = GlanceModifier.height(3.dp))
                SegmentBar(progress = bar.progress, over = bar.over)
                Spacer(modifier = GlanceModifier.height(8.dp))
            }
        }
    }
}
