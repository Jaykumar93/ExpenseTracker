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
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle

/** About 4x1: tap a category to open the Add expense sheet with it already chosen. */
class QuickAddWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { QuickAddContent(context) }
    }
}

class QuickAddWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickAddWidget()
}

private val QUICK_CATEGORIES = listOf("Food", "Transport", "Groceries")

@Composable
@GlanceComposable
private fun QuickAddContent(context: Context) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.card)
            .cornerRadius(24.dp)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QUICK_CATEGORIES.forEach { category ->
            QuickChip(context, category)
            Spacer(modifier = GlanceModifier.width(8.dp))
        }
        Box(
            modifier = GlanceModifier
                .size(40.dp)
                .cornerRadius(20.dp)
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

@Composable
@GlanceComposable
private fun RowScope.QuickChip(context: Context, category: String) {
    Box(
        modifier = GlanceModifier
            .defaultWeight()
            .height(40.dp)
            .cornerRadius(20.dp)
            .background(WidgetColors.accentSoft)
            .clickable(actionStartActivity(WidgetIntents.addExpense(context, category)))
            .semantics { contentDescription = "Add $category expense" },
        contentAlignment = Alignment.Center,
    ) {
        Text(text = category, style = WidgetText.body, maxLines = 1)
    }
}
