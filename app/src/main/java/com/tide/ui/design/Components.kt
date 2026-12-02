package com.tide.ui.design

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tide.domain.model.Money
import com.tide.domain.model.Txn
import com.tide.domain.model.TxnStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shared building blocks. Every touch target is at least 48dp. */

val CardShape: Shape = RoundedCornerShape(24.dp)
val SheetShape: Shape = RoundedCornerShape(28.dp)
val TileShape: Shape = RoundedCornerShape(16.dp)
val Pill: Shape = RoundedCornerShape(50)

enum class CardTone { Plain, Soft, Warn }

@Composable
fun TideCard(
    modifier: Modifier = Modifier,
    tone: CardTone = CardTone.Plain,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Tide.colors
    val bg = when (tone) { CardTone.Plain -> c.card; CardTone.Soft -> c.accentSoft; CardTone.Warn -> c.warnSoft }
    val border = if (tone == CardTone.Plain) BorderStroke(1.dp, c.line) else null
    val source = remember { MutableInteractionSource() }
    var m = modifier.fillMaxWidth()
    if (onClick != null) m = m.pressScale(source, 0.985f)
    m = m.clip(CardShape).background(bg)
    if (border != null) m = m.border(border, CardShape)
    if (onClick != null) m = m.clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
    Column(m.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun CtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    warn: Boolean = false,
    icon: String? = null,
    height: Dp = 48.dp,
) {
    val c = Tide.colors
    val bg = if (warn) c.warn else c.accent
    val fg = if (warn) c.warnSoft else c.onAccent
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.pressScale(source).heightIn(min = height).clip(Pill).background(bg)
            .clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) TideIcon(icon, tint = fg, size = 18.dp)
        Text(text, style = TideText.label, color = fg, textAlign = TextAlign.Center)
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: String? = null,
    warn: Boolean = false,
    height: Dp = 48.dp,
) {
    val c = Tide.colors
    val fg = if (warn) c.warn else c.ink
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.pressScale(source).heightIn(min = height).clip(Pill).background(c.card)
            .border(1.dp, if (warn) c.warn else c.line, Pill)
            .clickable(interactionSource = source, indication = LocalIndication.current, role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) TideIcon(icon, tint = fg, size = 18.dp)
        Text(text, style = TideText.bodyStrong, color = fg, textAlign = TextAlign.Center)
    }
}

@Composable
fun TideChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: String? = null) {
    val c = Tide.colors
    val bg by animateColorAsState(if (selected) c.ink else c.paper, tween(TideMotion.Micro), label = "chipBg")
    val fg by animateColorAsState(if (selected) c.paper else c.ink, tween(TideMotion.Micro), label = "chipFg")
    val source = remember { MutableInteractionSource() }
    Row(
        modifier.pressScale(source).heightIn(min = 48.dp).clip(Pill).background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, c.line, Pill))
            .semantics { role = Role.RadioButton; this.selected = selected }
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) TideIcon(icon, tint = fg, size = 18.dp)
        Text(text, style = TideText.bodyStrong, color = fg)
    }
}

@Composable
fun Segmented(options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Tide.colors
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.accentSoft).padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selectedIndex
            val pillColor by animateColorAsState(if (sel) c.card else Color.Transparent, tween(TideMotion.Standard, easing = TideMotion.Out), label = "segBg")
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(Pill)
                    .background(pillColor)
                    .semantics { role = Role.RadioButton; selected = sel }
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = if (sel) TideText.label else TideText.bodyStrong, color = if (sel) c.ink else c.ink2)
            }
        }
    }
}

/** A whole-row switch. The row is the tap target. */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: String? = null,
) {
    val c = Tide.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            }
            .clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) TideIcon(icon, tint = c.ink2)
        Column(Modifier.weight(1f)) {
            Text(title, style = TideText.bodyStrong, color = c.ink)
            if (subtitle != null) Text(subtitle, style = TideText.meta, color = c.ink3)
        }
        SwitchVisual(checked)
    }
}

@Composable
fun SwitchVisual(checked: Boolean) {
    val c = Tide.colors
    val track by animateColorAsState(if (checked) c.accent else c.paper2, tween(TideMotion.Standard), label = "switchTrack")
    val thumb by animateColorAsState(if (checked) c.onAccent else c.ink3, tween(TideMotion.Standard), label = "switchThumb")
    val shift by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "switchShift")
    Box(
        Modifier.width(52.dp).height(32.dp).clip(Pill)
            .background(track)
            .border(1.dp, if (checked) Color.Transparent else c.line, Pill),
    ) {
        Box(
            // offset, not padding: the spring overshoots its end point, and padding cannot be negative.
            Modifier.padding(3.dp).offset(x = shift).size(24.dp)
                .clip(CircleShape).background(thumb),
        )
    }
}

/** Round-cornered tile with the category icon in its colour. */
@Composable
fun CategoryIcon(category: String?, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val c = Tide.colors
    val tint = c.category(category)
    Box(
        modifier.size(size).clip(RoundedCornerShape(if (size >= 48.dp) 16.dp else 10.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        TideIcon(TideIcons.forCategory(category), tint = tint, size = if (size >= 48.dp) 22.dp else 18.dp)
    }
}

@Composable
fun BadgePill(text: String, warn: Boolean = false, muted: Boolean = false) {
    val c = Tide.colors
    val bg = when { warn -> c.warnSoft; muted -> c.paper2; else -> c.accentSoft }
    val fg = when { warn -> c.warn; muted -> c.ink2; else -> c.accent }
    Box(Modifier.heightIn(min = 24.dp).clip(Pill).background(bg).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
        Text(text, style = TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = fg)
    }
}

/** The pace status under the gauge: dashed mark plus words. Never colour alone. */
@Composable
fun StatusChip(text: String, over: Boolean) {
    val c = Tide.colors
    val bg = if (over) c.warnSoft else c.accentSoft
    val fg = if (over) c.warn else c.accent
    Row(
        Modifier.heightIn(min = 32.dp).clip(Pill).background(bg).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(16.dp).height(1.5.dp).background(fg))
        Text(text, style = TideText.bodyStrong, color = fg)
    }
}

/** Thin progress bar with an optional dashed pace marker (0f..1f). */
@Composable
fun TideTrack(progress: Float, modifier: Modifier = Modifier, over: Boolean = false, paceMarker: Float? = null) {
    val c = Tide.colors
    val fill = if (over) c.warn else c.accent
    val shown by animateFloatAsState(progress.coerceIn(0f, 1f), tween(TideMotion.Slow, easing = TideMotion.Out), label = "track")
    Box(modifier.fillMaxWidth().height(8.dp)) {
        Box(Modifier.matchParentSize().clip(Pill).background(c.accentSoft))
        Box(Modifier.fillMaxWidth(shown).height(8.dp).clip(Pill).background(fill))
        if (paceMarker != null) {
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.matchParentSize()) {
                Box(
                    Modifier.padding(start = maxWidth * paceMarker.coerceIn(0f, 1f)).width(2.dp).height(8.dp)
                        .background(c.ink2.copy(alpha = 0.7f)),
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = Tide.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = TideText.section, color = c.ink)
        if (action != null && onAction != null) {
            Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onAction).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                Text(action, style = TideText.bodyStrong, color = c.accent)
            }
        }
    }
}

@Composable
fun IconCircleButton(icon: String, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, badge: Boolean = false) {
    val c = Tide.colors
    val source = remember { MutableInteractionSource() }
    Box(
        modifier.pressScale(source).size(48.dp).clip(CircleShape).background(c.card).border(1.dp, c.line, CircleShape)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        TideIcon(icon, tint = c.ink)
        if (badge) Box(Modifier.align(Alignment.TopEnd).padding(top = 11.dp, end = 12.dp).size(8.dp).clip(CircleShape).background(c.warn))
    }
}

/** Header for pushed screens: back button and a serif title. */
@Composable
fun TideTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        IconCircleButton("back", "Back", onBack)
        Text(title, style = TideText.subTitle, color = Tide.colors.ink, modifier = Modifier.weight(1f))
        actions()
    }
}

private val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
private val dayFmt = SimpleDateFormat("EEE d MMM", Locale.getDefault())

fun formatTime(millis: Long): String = timeFmt.format(Date(millis)).lowercase(Locale.getDefault())
fun formatDay(millis: Long): String = dayFmt.format(Date(millis))

/** One payment row. If it is a guess, an "Is this X?" link under it confirms in one tap. */
@Composable
fun TxnRow(txn: Txn, onClick: () -> Unit, modifier: Modifier = Modifier, onConfirm: (() -> Unit)? = null) {
    val c = Tide.colors
    val cat = txn.displayCategory
    val meta = when (txn.status) {
        TxnStatus.OK -> "$cat · ${formatTime(txn.occurredAt)}"
        TxnStatus.GUESS -> "Guess: $cat · ${formatTime(txn.occurredAt)}"
        TxnStatus.NONE -> "Needs a category · ${formatTime(txn.occurredAt)}"
    }
    val shareNote = if (txn.sharePaise != null) " · Your share of ${Money.format(txn.amountPaise)}" else ""
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(TileShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryIcon(cat)
            Column(Modifier.weight(1f)) {
                Text(txn.merchant, style = TideText.bodyStrong, color = c.ink)
                Text(meta + shareNote, style = TideText.meta, color = c.ink3)
            }
            Text(
                (if (txn.direction == com.tide.domain.model.Direction.CREDIT) "+" else "") + Money.format(txn.myPaise),
                style = TideText.label, color = if (txn.direction == com.tide.domain.model.Direction.CREDIT) c.accent else c.ink,
            )
        }
        if (txn.status == TxnStatus.GUESS && onConfirm != null && cat != null) {
            Box(
                Modifier.padding(start = 64.dp, bottom = 8.dp).heightIn(min = 32.dp).clip(Pill)
                    .border(BorderStroke(1.dp, c.ink2), Pill).clickable(role = Role.Button, onClick = onConfirm)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("Is this $cat?", style = TideText.meta.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = c.ink2) }
        }
    }
}

/** Bottom sheet styled for Tide. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TideSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = Tide.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.card,
        contentColor = c.ink,
        scrimColor = c.scrim,
        shape = SheetShape,
    ) {
        Column(Modifier.padding(PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = TideText.meta, color = Tide.colors.ink3, modifier = modifier)
}

/** A grouped list container: rounded card whose children are separated by hairlines. */
@Composable
fun TideGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = Tide.colors
    Column(modifier.fillMaxWidth().clip(CardShape).background(c.card).border(1.dp, c.line, CardShape), content = content)
}

@Composable
fun HairlineDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Tide.colors.line))
}
