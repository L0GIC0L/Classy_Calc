@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import android.content.ClipData
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.l0gic0l.casiocalc.data.ToolField
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.Stack
import com.l0gic0l.casiocalc.ui.expressive.morphPath
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.keypad.constant
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.LocalPrefs
import com.l0gic0l.casiocalc.ui.theme.corner
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * What the fields of a tool with a screen of its own hold, by key. It lives in the view model under
 * [id], so it is saved, backed up and cleared with everything else. A field nobody typed in yet holds
 * its default.
 */
@Stable
class ToolForm(private val vm: CalcViewModel, private val id: String, vararg defaults: Pair<String, String>) {
    private val defaults = defaults.toMap()

    operator fun get(key: String): String = vm.toolInputs[id]?.get(key)?.text ?: defaults[key].orEmpty()

    // An emptied field is marked as such, or its default would come back.
    operator fun set(key: String, text: String) = vm.setToolField(id, key, ToolField(text, if (text.isEmpty()) "-" else ""))

    /** The option picked in a choice of [count]. */
    fun index(key: String, count: Int): Int = get(key).toIntOrNull()?.coerceIn(0, count - 1) ?: 0

    /** What a field says as a number, with prefixes such as 4k7 and small sums read as in the formula screens. */
    fun number(key: String): Double? = Quantity.parse(get(key))?.value

    /** Something was typed that is not a number. */
    fun unreadable(key: String): Boolean = get(key).isNotBlank() && number(key) == null

    /** A day picked with a [DateRow], or [default]. */
    fun date(key: String, default: LocalDate): LocalDate = runCatching { LocalDate.parse(get(key)) }.getOrDefault(default)

    fun clear() = vm.clearTool(id)
}

@Composable
internal fun rememberToolForm(vm: CalcViewModel, id: String, vararg defaults: Pair<String, String>): ToolForm = remember(vm, id) { ToolForm(vm, id, *defaults) }

/** A number as the tools show it, to the figures chosen in Settings. */
@Composable
internal fun figures(x: Double, digits: Int = LocalPrefs.current.toolDigits): String = Quantity.figures(x, digits)

/** A tap to feel, if key vibration is on in Settings. */
@Composable
internal fun rememberTap(): () -> Unit {
    val view = LocalView.current
    val prefs = LocalPrefs.current
    return { if (prefs.haptics) view.performHapticFeedback(prefs.hapticStrength.constant) }
}

/** A number such as "-2.05E-3" as it is written by hand: −2.05 × 10⁻³. */
internal fun written(number: String): String {
    val at = number.indexOf('E')
    val plain = (if (at < 0) number else number.take(at)).replace('-', '−')
    return if (at < 0) plain else plain + " × 10" + number.drop(at + 1).map { if (it == '-' || it == '−') '⁻' else "⁰¹²³⁴⁵⁶⁷⁸⁹"[it - '0'] }.joinToString("")
}

/** Puts a text on the clipboard; Android itself says so. */
@Composable
internal fun rememberCopy(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    return { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Classy Calc", text))) } }
}

/**
 * A tool's screen: the title, any [tabs], and a page of cards that arrive one after another. [form]
 * gets a Reset button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ToolScreen(
    title: String,
    onBack: () -> Unit,
    form: ToolForm? = null,
    tabs: List<String> = emptyList(),
    initialTab: Int = 0,
    actions: @Composable RowScope.() -> Unit = {},
    page: @Composable (Int) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    ToolScaffold(
        title, onBack,
        actions = {
            actions()
            if (form != null) TextButton(onClick = form::clear) { Text("Reset") }
        },
    ) { m ->
        Column(m) {
            val names: @Composable () -> Unit = {
                tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t, maxLines = 1) }) }
            }
            if (tabs.size > 3) PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp, tabs = names)
            else if (tabs.isNotEmpty()) PrimaryTabRow(selectedTabIndex = tab, tabs = names)
            if (tabs.isEmpty()) ToolPage(Modifier) { Cascade { page(0) } }
            else TabPages(tab) { t -> ToolPage(Modifier) { Cascade(Modifier.padding(top = 8.dp)) { page(t) } } }
        }
    }
}

/** The page of the chosen [tab]; a new one comes in from the side its tab is on. */
@Composable
internal fun TabPages(tab: Int, modifier: Modifier = Modifier, page: @Composable (Int) -> Unit) {
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedContent(
        tab, modifier,
        transitionSpec = {
            val side = if (targetState > initialState) 1 else -1
            (slideInHorizontally(slide) { side * it / 3 } + fadeIn(fade)) togetherWith
                (slideOutHorizontally(slide) { -side * it / 3 } + fadeOut(fade)) using SizeTransform(clip = false)
        },
        label = "tab",
    ) { page(it) }
}

/** Cards under one another that spring up into place in turn the first time they are shown. */
@Composable
internal fun Cascade(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var played by rememberSaveable { mutableStateOf(false) }
    val moving = decorativeMotion()
    val progress = remember { List(9) { Animatable(if (played || !moving) 1f else 0f) } }
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (played || !moving) return@LaunchedEffect
        progress.forEachIndexed { i, p ->
            launch {
                delay(45L * i)
                p.animateTo(1f, spec)
            }
        }
        played = true
    }
    Layout(content, modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = 14.dp.roundToPx()
        val placed = measurables.map { it.measure(constraints.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity)) }
        val shown = placed.filter { it.height > 0 }
        // The gap after a card that is only just opening grows with it.
        val gaps = shown.dropLast(1).map { it.height.coerceAtMost(gap) }
        layout(constraints.maxWidth, shown.sumOf { it.height } + gaps.sum()) {
            var y = 0
            shown.forEachIndexed { i, card ->
                card.placeWithLayer(0, y) {
                    val p = progress[i.coerceAtMost(progress.lastIndex)].value
                    if (p != 1f) {
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 40.dp.toPx()
                        scaleX = 0.94f + 0.06f * p
                        scaleY = scaleX
                    }
                }
                y += card.height + (gaps.getOrNull(i) ?: 0)
            }
        }
    }
}

/** The place of an [answer] that was asked for: it scrolls into view, and starts afresh, whenever there is a new one. */
@Composable
internal fun InView(answer: Any, content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(answer) {
        delay(120)
        requester.bringIntoView()
    }
    Box(Modifier.bringIntoViewRequester(requester)) { key(answer) { content() } }
}

/** A box to type in: [unit] stands after the text, [note] under it, and [error] takes its place when something is wrong. */
internal class Entry(
    val key: String,
    val label: String,
    val hint: String = "Enter value",
    val unit: String = "",
    val note: String? = null,
    val error: String? = null,
    val keyboard: KeyboardType = KeyboardType.Decimal,
    val capitals: KeyboardCapitalization = KeyboardCapitalization.None,
    val lines: Int = 1,
)

/** [entries] in a stack, stored in [form]. A field that should hold a number says so when it does not. */
@Composable
internal fun ToolEntries(form: ToolForm, vararg entries: Entry) {
    Stack(entries.toList()) { e, shape ->
        val wrong = e.error ?: "Not a number this field can read".takeIf { e.keyboard == KeyboardType.Decimal && form.unreadable(e.key) }
        EntryRow(e, form[e.key], shape, wrong) { form[e.key] = it }
    }
}

@Composable
internal fun EntryRow(entry: Entry, value: String, shape: Shape, error: String? = entry.error, computed: Boolean = false, onChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    val container by animateColorAsState(
        if (error != null) scheme.errorContainer else if (computed) scheme.secondaryContainer else scheme.surfaceContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "entry",
    )
    val content = if (error != null) scheme.onErrorContainer else if (computed) scheme.onSecondaryContainer else scheme.onSurface
    val quiet = if (error != null || computed) content.copy(alpha = 0.85f) else scheme.onSurfaceVariant
    Surface(
        shape = shape,
        color = container,
        contentColor = content,
        border = if (focused) BorderStroke(2.dp, scheme.primary) else null,
        // A tap beside the text still starts typing.
        modifier = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { runCatching { focus.requestFocus() } } },
    ) {
        Row(Modifier.heightIn(min = 72.dp).padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                // The field carries the name for TalkBack and tests, so the label is not read twice.
                Text(entry.label, style = MaterialTheme.typography.labelLarge, color = quiet, modifier = Modifier.clearAndSetSemantics {})
                val style = MaterialTheme.typography.titleLarge.copy(color = content, fontWeight = if (computed) FontWeight.Bold else null)
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = entry.lines == 1,
                    maxLines = if (entry.lines == 1) 1 else entry.lines + 4,
                    textStyle = style,
                    cursorBrush = SolidColor(scheme.primary),
                    interactionSource = interaction,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = entry.keyboard, capitalization = entry.capitals, autoCorrectEnabled = entry.keyboard == KeyboardType.Text && entry.lines > 1,
                        imeAction = if (entry.lines > 1) ImeAction.Default else ImeAction.Next,
                    ),
                    decorationBox = { inner ->
                        Box(Modifier.padding(vertical = 4.dp)) {
                            if (value.isEmpty()) Text(entry.hint, style = style, color = scheme.outline, modifier = Modifier.clearAndSetSemantics {})
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics {
                        contentDescription = entry.label
                        if (error != null) error(error)
                    },
                )
                (error ?: entry.note)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = quiet) }
            }
            if (entry.unit.isNotEmpty()) Text(entry.unit, style = MaterialTheme.typography.titleMedium, color = quiet, modifier = Modifier.padding(horizontal = 8.dp))
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange("") }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Clear ${entry.label}", modifier = Modifier.size(20.dp))
                }
            } else {
                Spacer(Modifier.size(40.dp))
            }
        }
    }
}

internal val LONG_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM uuuu", Locale.UK)

/** A day, which a calendar changes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateRow(label: String, date: LocalDate, shape: Shape = corner(24.dp), onPick: (LocalDate) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    Surface(onClick = { open = true }, shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 72.dp).padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                RollingText(date.format(LONG_DATE), Modifier.padding(vertical = 4.dp), MaterialTheme.typography.titleLarge)
            }
            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick a date", tint = scheme.primary)
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * 86_400_000)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onPick(LocalDate.ofEpochDay(Math.floorDiv(it, 86_400_000L))) }
                    open = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
        ) { DatePicker(state) }
    }
}

/** A choice between a few [options], on a card of its own unless a [shape] makes it part of a stack. */
@Composable
internal fun ChoiceCard(label: String?, options: List<String>, selected: Int, perRow: Int = 4, shape: Shape = corner(24.dp), onSelect: (Int) -> Unit) {
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (label != null) Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 6.dp))
            ConnectedChoice(options, selected, perRow = perRow, onSelect = onSelect)
        }
    }
}

/** A whole number with a button on either side; [below] adds to the card. */
@Composable
internal fun StepperCard(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, shape: Shape = corner(24.dp), below: @Composable (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                FilledTonalIconButton(onClick = { onChange(value - 1) }, enabled = value > range.first, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Remove, contentDescription = "Fewer: $label") }
                Box(Modifier.widthIn(min = 56.dp), contentAlignment = Alignment.Center) {
                    RollingText("$value", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
                }
                FilledTonalIconButton(onClick = { onChange(value + 1) }, enabled = value < range.last, shapes = IconButtonDefaults.shapes()) { Icon(Icons.Default.Add, contentDescription = "More: $label") }
            }
            below?.invoke()
        }
    }
}

/** Something that is on or off; a tap anywhere on the row turns it. */
@Composable
internal fun SwitchRow(title: String, checked: Boolean, note: String? = null, shape: Shape = corner(24.dp), leading: @Composable (() -> Unit)? = null, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = shape, color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth().clip(shape).toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Row(Modifier.heightIn(min = 64.dp).padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Column(Modifier.weight(1f).padding(start = if (leading == null) 0.dp else 14.dp, end = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
            }
            Switch(checked, onCheckedChange = null, thumbContent = if (checked) ({ Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }) else null)
        }
    }
}

/** The one thing to do on a screen: a large button whose corners tighten under the finger. */
@Composable
internal fun MainButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val height = ButtonDefaults.MediumContainerHeight
    Button(
        onClick, shapes = ButtonDefaults.shapesFor(height), enabled = enabled, contentPadding = ButtonDefaults.contentPaddingFor(height),
        modifier = modifier.fillMaxWidth().heightIn(min = height),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)))
        Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(height)))
        Text(text, style = ButtonDefaults.textStyleFor(height))
    }
}

/** A lesser thing to do, beside a [MainButton] and as tall. */
@Composable
internal fun SideButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val height = ButtonDefaults.MediumContainerHeight
    FilledTonalButton(onClick, shapes = ButtonDefaults.shapesFor(height), contentPadding = ButtonDefaults.contentPaddingFor(height), modifier = modifier.heightIn(min = height)) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.iconSizeFor(height)))
            Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(height)))
        }
        Text(text, style = ButtonDefaults.textStyleFor(height))
    }
}

/** The style for a large answer: smaller for longer ones, so they stay on one line of a phone. */
@Composable
private fun answerStyle(text: String): TextStyle {
    val length = text.length * LocalDensity.current.fontScale
    return MaterialTheme.typography.displaySmall.copy(
        fontWeight = FontWeight.Bold,
        fontSize = when {
            length <= 10 -> 42.sp
            length <= 14 -> 34.sp
            length <= 19 -> 26.sp
            else -> 21.sp
        },
    )
}

/** The answer the screen is for, large; a tap copies it. [below] adds to the card. */
@Composable
internal fun AnswerCard(label: String, answer: String, note: String? = null, below: @Composable (ColumnScope.() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val copy = rememberCopy()
    Surface(
        shape = corner(32.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(Modifier.clickable(onClickLabel = "Copy") { copy(answer) }.padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.85f))
            if (answer.length <= 24) RollingText(answer, style = answerStyle(answer), color = scheme.onPrimaryContainer)
            else Text(answer, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer.copy(alpha = 0.85f)) }
            below?.invoke(this)
        }
    }
}

/** Smaller answers side by side, [perRow] in a row. */
@Composable
internal fun AnswerTiles(tiles: List<Pair<String, String>>, perRow: Int = 2) {
    val scheme = MaterialTheme.colorScheme
    val copy = rememberCopy()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(perRow).forEachIndexed { r, row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEachIndexed { i, (label, value) ->
                    // The two container colours alternate like a chessboard.
                    val second = (r + i) % 2 == 1
                    Surface(
                        shape = corner(24.dp),
                        color = if (second) scheme.tertiaryContainer else scheme.secondaryContainer,
                        contentColor = if (second) scheme.onTertiaryContainer else scheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        Column(Modifier.clickable(onClickLabel = "Copy") { copy(value) }.padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                            val length = value.length * LocalDensity.current.fontScale * perRow / 2
                            val size = if (length <= 10) 24.sp else if (length <= 14) 19.sp else 15.sp
                            val style = MaterialTheme.typography.headlineSmall.copy(fontSize = size, fontWeight = FontWeight.Bold)
                            val spoken = Modifier.padding(top = 6.dp).semantics { contentDescription = "$label = $value" }
                            if (length <= 18) RollingText(value, spoken, style = style) else Text(value, spoken, style = style)
                        }
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** One line of a list of answers; [mark] is a coloured dot before it, [strong] makes it stand out. */
internal class Line(val label: String, val value: String, val note: String? = null, val mark: Color? = null, val strong: Boolean = false)

/** Answers under one another, which a tap copies. [code] sets them in fixed-width type. */
@Composable
internal fun AnswerLines(lines: List<Line>, code: Boolean = false, onTap: ((Int) -> Unit)? = null) {
    val copy = rememberCopy()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        lines.forEachIndexed { i, line -> LineRow(line, stackShape(i, lines.size), code, if (onTap != null) "Use" else "Copy") { if (onTap != null) onTap(i) else copy(line.value) } }
    }
}

@Composable
private fun LineRow(line: Line, shape: Shape, code: Boolean, tapLabel: String, onTap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (line.strong) scheme.secondaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "line")
    val content = if (line.strong) scheme.onSecondaryContainer else scheme.onSurface
    // Long values go under their label rather than being squeezed beside it.
    val long = line.value.length > if (code) 18 else 22
    Surface(shape = shape, color = container, contentColor = content, modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClickLabel = tapLabel, onClick = onTap)) {
        val labels: @Composable (Modifier) -> Unit = { m ->
            Column(m) {
                Text(line.label, style = MaterialTheme.typography.bodyLarge)
                line.note?.takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (line.strong) content.copy(alpha = 0.8f) else scheme.onSurfaceVariant) }
            }
        }
        val value: @Composable (Modifier, TextAlign) -> Unit = { m, align ->
            Text(
                line.value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = if (code) FontFamily.Monospace else null, fontWeight = FontWeight.SemiBold),
                textAlign = align,
                modifier = m.semantics { contentDescription = "${line.label} = ${line.value}" },
            )
        }
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            line.mark?.let { Surface(shape = corner(6.dp), color = it, border = BorderStroke(1.dp, scheme.outlineVariant), modifier = Modifier.padding(end = 14.dp).size(18.dp)) {} }
            if (long) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    labels(Modifier)
                    value(Modifier, TextAlign.Start)
                }
            } else {
                labels(Modifier.weight(1f))
                value(Modifier.padding(start = 12.dp), TextAlign.End)
            }
        }
    }
}

/** A remark under a card; with [wrong] it says what has to be put right. */
@Composable
internal fun ToolNote(text: String, wrong: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    if (wrong) {
        Surface(shape = corner(24.dp), color = scheme.errorContainer, contentColor = scheme.onErrorContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PriorityHigh, contentDescription = null)
                Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    } else {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 1.dp).size(18.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

/** What to do where there is nothing to see yet, under a large badge that turns slowly. */
@Composable
internal fun NothingYet(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val seconds by rememberSeconds(decorativeMotion())
    val morph = remember { Morph(MaterialShapes.Cookie12Sided, MaterialShapes.Cookie12Sided) }
    Column(modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) { drawPath(morphPath(morph, 0f, size, degrees = seconds * 12f % 360f), scheme.primaryContainer) }
            Icon(icon, contentDescription = null, tint = scheme.onPrimaryContainer, modifier = Modifier.size(56.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp))
    }
}

/** A yes or a no, on a badge whose outline changes with it. A no is only painted as something [wrong] where it is. */
@Composable
internal fun Verdict(good: Boolean, title: String, note: String? = null, wrong: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (good) scheme.primaryContainer else if (wrong) scheme.errorContainer else scheme.secondaryContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "verdict")
    val badge by animateColorAsState(if (good) scheme.primary else if (wrong) scheme.error else scheme.secondary, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "badge")
    val content = if (good) scheme.onPrimaryContainer else if (wrong) scheme.onErrorContainer else scheme.onSecondaryContainer
    Surface(shape = corner(28.dp), color = container, contentColor = content, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = rememberMorphingShape(if (good) MaterialShapes.Cookie9Sided else if (wrong) MaterialShapes.SoftBurst else MaterialShapes.Cookie4Sided), color = badge, contentColor = if (good) scheme.onPrimary else if (wrong) scheme.onError else scheme.onSecondary, modifier = Modifier.size(52.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(if (good) Icons.Default.Check else Icons.Default.Close, contentDescription = null) }
            }
            Column(Modifier.padding(start = 16.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
