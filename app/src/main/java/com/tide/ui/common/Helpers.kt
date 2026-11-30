package com.tide.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tide.domain.model.Habit
import com.tide.domain.model.Money
import com.tide.ui.design.Tide
import com.tide.ui.design.TideText
import com.tide.ui.design.TileShape
import kotlinx.coroutines.delay

/** Helpers shared by the detail screens and sheets. */

/** Full-screen background plus status-bar inset. Bottom insets are added by whoever owns a bottom bar. */
@Composable
fun Modifier.tideScreen(): Modifier = this.fillMaxSize().background(Tide.colors.paper).statusBarsPadding()

/** Chips that wrap onto more rows instead of scrolling out of sight. 12dp between controls. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

/**
 * Text input with a visible label above it (a placeholder is only an example), and an inline
 * error that is announced and styled in the warm tone.
 */
@Composable
fun TideTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    error: String? = null,
    focusRequester: FocusRequester? = null,
    singleLine: Boolean = true,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    val c = Tide.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = TideText.meta, color = c.ink3)
        var fieldModifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(TileShape)
            .background(c.paper)
            .border(1.dp, if (error != null) c.warn else c.line, TileShape)
        if (focusRequester != null) fieldModifier = fieldModifier.focusRequester(focusRequester)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier.semantics { contentDescription = label },
            textStyle = TideText.bodyText.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            singleLine = singleLine,
            visualTransformation = visualTransformation,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
            decorationBox = { inner ->
                Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = TideText.bodyText, color = c.ink3)
                    }
                    inner()
                }
            },
        )
        if (error != null) {
            Text(
                error, style = TideText.meta, color = c.warn,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
    }
}

/** A short message near the bottom. Clears itself after a few seconds. Place inside a Box. */
@Composable
fun BoxScope.TideToast(message: String?, onDone: () -> Unit) {
    val c = Tide.colors
    var shown by remember { mutableStateOf("") }
    if (message != null) shown = message
    LaunchedEffect(message) {
        if (message != null) {
            delay(3600)
            onDone()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            Modifier.clip(TileShape).background(c.ink).padding(horizontal = 16.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(shown, style = TideText.bodyStrong, color = c.paper)
        }
    }
}

fun digitsOnly(s: String, max: Int = 9): String = s.filter { it.isDigit() }.take(max)

/** Whole rupees typed by the user, 0 when empty. */
fun parseRupees(s: String): Long = s.filter { it.isDigit() }.toLongOrNull() ?: 0L

private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun weekdaysText(days: Set<Int>): String {
    val s = days.filter { it in 1..7 }.sorted()
    return when {
        s.isEmpty() || s.size == 7 -> "Every day"
        s == listOf(1, 2, 3, 4, 5) -> "Mon to Fri"
        s == listOf(6, 7) -> "Weekends"
        s.size > 2 && s.last() - s.first() == s.size - 1 -> "${dayNames[s.first() - 1]} to ${dayNames[s.last() - 1]}"
        else -> s.joinToString(", ") { dayNames[it - 1] }
    }
}

fun hourLabel(h: Int): String {
    val hh = ((h % 24) + 24) % 24
    val suffix = if (hh < 12) "am" else "pm"
    val shown = if (hh % 12 == 0) 12 else hh % 12
    return "$shown $suffix"
}

fun habitWhen(h: Habit): String = "${weekdaysText(h.weekdays)}, ${hourLabel(h.startHour)} to ${hourLabel(h.endHour)}"

fun habitAmount(h: Habit): String =
    if (h.minPaise == h.maxPaise) Money.format(h.minPaise) else "${Money.format(h.minPaise)} to ${Money.format(h.maxPaise)}"

fun ordinal(n: Int): String {
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$n$suffix"
}
