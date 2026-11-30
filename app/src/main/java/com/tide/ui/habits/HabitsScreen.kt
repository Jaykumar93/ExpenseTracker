package com.tide.ui.habits

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.tide.domain.model.Habit
import com.tide.domain.model.Money
import com.tide.domain.model.RecurringCandidate
import com.tide.domain.model.Settings
import com.tide.domain.repo.HabitRepository
import com.tide.domain.repo.SettingsRepository
import com.tide.ui.common.habitAmount
import com.tide.ui.common.habitWhen
import com.tide.ui.common.ordinal
import com.tide.ui.common.tideScreen
import com.tide.ui.design.BadgePill
import com.tide.ui.design.CardTone
import com.tide.ui.design.CategoryIcon
import com.tide.ui.design.CtaButton
import com.tide.ui.design.GhostButton
import com.tide.ui.design.HairlineDivider
import com.tide.ui.design.SectionHeader
import com.tide.ui.design.Tide
import com.tide.ui.design.TideCard
import com.tide.ui.design.TideGroup
import com.tide.ui.design.TideText
import com.tide.ui.design.TideTopBar
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val habits: HabitRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    val items: StateFlow<List<Habit>> =
        habits.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val candidates: StateFlow<List<RecurringCandidate>> =
        habits.observeCandidates().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val settings: StateFlow<Settings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    init {
        viewModelScope.launch { runCatching { habits.refresh() } }
    }

    fun setThreshold(value: Int) {
        viewModelScope.launch { settingsRepo.update { it.copy(autoSaveThreshold = value) } }
    }

    fun setActive(id: Long, active: Boolean) {
        viewModelScope.launch { habits.setActive(id, active) }
    }

    fun forget(id: Long) {
        viewModelScope.launch { habits.forget(id) }
    }

    fun accept(candidate: RecurringCandidate) {
        viewModelScope.launch { habits.acceptCandidate(candidate) }
    }

    fun dismiss(candidate: RecurringCandidate) {
        viewModelScope.launch { habits.dismissCandidate(candidate) }
    }
}

/** Everything the app has learned. Each pattern can be paused or forgotten. */
@Composable
fun HabitsScreen(onBack: () -> Unit) {
    val vm: HabitsViewModel = hiltViewModel()
    val c = Tide.colors
    val habits by vm.items.collectAsStateWithLifecycle()
    val candidates by vm.candidates.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    Column(
        Modifier.tideScreen().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        TideTopBar("What it has learned", onBack)
        Text(
            "Patterns from your payments. It uses them to guess a category. Edit or forget any of them.",
            style = TideText.bodyText, color = c.ink2,
        )

        ThresholdCard(settings.autoSaveThreshold, vm::setThreshold)

        if (habits.isEmpty()) {
            TideCard(tone = CardTone.Soft) {
                Text("Nothing learned yet", style = TideText.title16, color = c.ink)
                Text("Tag a few payments and patterns will appear here.", style = TideText.bodyText, color = c.ink2)
            }
        }

        habits.forEach { h -> HabitCard(h, onToggle = { vm.setActive(h.id, !h.active) }, onForget = { vm.forget(h.id) }) }

        candidates.firstOrNull()?.let { cand ->
            TideCard(tone = CardTone.Soft) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("A new pattern", style = TideText.title16, color = c.ink)
                    BadgePill("${candidates.size} to review")
                }
                Text(
                    "${cand.merchant}, ${Money.format(cand.amountPaise)} on the ${ordinal(cand.dayOfMonth)}, " +
                        "${cand.occurrences} times in a row. Tag it ${cand.category} automatically?",
                    style = TideText.bodyText, color = c.ink,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CtaButton("Yes, automate", onClick = { vm.accept(cand) }, modifier = Modifier.weight(1f))
                    GhostButton("Not now", onClick = { vm.dismiss(cand) }, modifier = Modifier.weight(1f))
                }
            }
        }

        if (candidates.isNotEmpty()) {
            SectionHeader("Recurring bills found")
            TideGroup {
                candidates.forEachIndexed { i, cand ->
                    if (i > 0) HairlineDivider()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryIcon(cand.category, size = 32.dp)
                        Column(Modifier.weight(1f)) {
                            Text(cand.merchant, style = TideText.bodyStrong, color = c.ink)
                            Text("${ordinal(cand.dayOfMonth)} of every month", style = TideText.meta, color = c.ink3)
                        }
                        Text(Money.format(cand.amountPaise), style = TideText.label, color = c.ink)
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(24.dp))
    }
}

@Composable
private fun ThresholdCard(threshold: Int, onCommit: (Int) -> Unit) {
    val c = Tide.colors
    var slider by remember(threshold) { mutableFloatStateOf(threshold.toFloat()) }
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Save without asking above", style = TideText.label, color = c.ink)
            Text("${slider.toInt()}%", style = TideText.label, color = c.ink)
        }
        Slider(
            value = slider,
            onValueChange = { slider = it },
            onValueChangeFinished = { onCommit(slider.toInt()) },
            valueRange = 60f..99f,
            steps = 38,
            colors = SliderDefaults.colors(
                thumbColor = c.accent, activeTrackColor = c.accent, inactiveTrackColor = c.accentSoft,
                activeTickColor = c.accent, inactiveTickColor = c.accentSoft,
            ),
            modifier = Modifier.heightIn(min = 48.dp)
                .semantics { contentDescription = "Save without asking above ${slider.toInt()} percent sure" },
        )
        Text("Below this, it asks you first.", style = TideText.meta, color = c.ink3)
    }
}

@Composable
private fun HabitCard(habit: Habit, onToggle: () -> Unit, onForget: () -> Unit) {
    val c = Tide.colors
    TideCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(habit.name, style = TideText.title16, color = c.ink, modifier = Modifier.weight(1f))
            if (habit.active) BadgePill("${habit.confidence}% sure") else BadgePill("Paused", muted = true)
        }
        Text("${habitWhen(habit)} · ${habitAmount(habit)}", style = TideText.bodyText, color = c.ink2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CategoryIcon(habit.category, size = 32.dp)
            Text("Tagged ${habit.category} · seen ${habit.support} times", style = TideText.bodyText, color = c.ink)
        }
        if (habit.sampleHours.isNotEmpty()) TimeLine(habit.sampleHours)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GhostButton(if (habit.active) "Pause" else "Resume", onClick = onToggle, modifier = Modifier.weight(1f))
            GhostButton("Forget", onClick = onForget, icon = "trash", modifier = Modifier.weight(1f))
        }
    }
}

/** A 24-hour line with a dot for each past payment. Decorative, described for screen readers. */
@Composable
private fun TimeLine(hours: List<Float>) {
    val c = Tide.colors
    Column(
        Modifier.fillMaxWidth().semantics { contentDescription = "Past payments by time of day, ${hours.size} marked" },
    ) {
        Canvas(Modifier.fillMaxWidth().height(16.dp)) {
            val y = size.height / 2f
            drawLine(c.line, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
            hours.forEach { h ->
                val x = (h.coerceIn(0f, 24f) / 24f) * size.width
                drawCircle(c.accent, radius = 4.5.dp.toPx(), center = Offset(x, y))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("12 am", style = TideText.meta, color = c.ink3)
            Text("12 pm", style = TideText.meta, color = c.ink3)
            Text("12 am", style = TideText.meta, color = c.ink3)
        }
    }
}

