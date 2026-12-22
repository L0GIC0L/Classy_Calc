package com.l0gic0l.casiocalc.ui.basen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoundEffectOnInteraction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.basen.BaseN
import com.l0gic0l.casiocalc.math.basen.Radix
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.adaptive.HingeSplit
import com.l0gic0l.casiocalc.ui.adaptive.currentFold
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.keypad.KeyCap
import com.l0gic0l.casiocalc.ui.keypad.KeyStyle
import com.l0gic0l.casiocalc.ui.keypad.KeyText
import com.l0gic0l.casiocalc.ui.keypad.LocalKeypadLook
import com.l0gic0l.casiocalc.ui.keypad.constant
import com.l0gic0l.casiocalc.ui.motion.shaking
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.rememberCopy

private class BKey(val label: String, val insert: String? = null, val action: String? = null, val digit: Int = -1, val style: KeyStyle = KeyStyle.FUNCTION)

private fun digit(label: String) = BKey(label, label, digit = label.toInt(16), style = KeyStyle.NUMBER)
private fun operator(label: String) = BKey(label, label, style = KeyStyle.OPERATOR)

private val keyRows = listOf(
    listOf("A", "B", "C", "D", "E", "F").map(::digit),
    listOf(BKey("and", " and "), BKey("or", " or "), BKey("xor", " xor "), BKey("xnor", " xnor "), BKey("not", "not "), BKey("Neg", "Neg ")),
    listOf(BKey("d", "d"), BKey("h", "h"), BKey("b", "b"), BKey("o", "o"), BKey("(", "("), BKey(")", ")")),
    listOf(digit("7"), digit("8"), digit("9"), BKey("DEL", action = "del", style = KeyStyle.DELETE), BKey("AC", action = "ac", style = KeyStyle.CLEAR)),
    listOf(digit("4"), digit("5"), digit("6"), operator("×"), operator("÷")),
    listOf(digit("1"), digit("2"), digit("3"), operator("+"), operator("−")),
    listOf(digit("0"), BKey("Ans", action = "ans"), BKey("EXE", action = "exe", style = KeyStyle.EXE)),
)

private val words = listOf("xnor", "xor", "and", "or", "not", "Neg")

/** Whole numbers of 32 bits in four bases at once, which follow every key that is pressed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BaseNScreen(vm: CalcViewModel, onBack: () -> Unit) {
    var radix by rememberSaveable { mutableStateOf(Radix.DEC) }
    var text by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<Int?>(null) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val view = LocalView.current
    // What stands there so far, where it already means something.
    val typed = remember(text, radix) { runCatching { BaseN.evaluate(text, radix) }.getOrNull() }
    var last by rememberSaveable { mutableStateOf<Int?>(null) }

    /** Half an expression means nothing yet: the bases keep showing what came before it. */
    fun write(new: String) {
        text = new
        val v = runCatching { BaseN.evaluate(new, radix) }.getOrNull()
        if (v != null) last = v else if (new.isBlank()) last = result
    }

    fun press(k: BKey) {
        if (vm.prefs.haptics) view.performHapticFeedback(vm.prefs.hapticStrength.constant)
        error = null
        when (k.action) {
            "del" -> write(text.trimEnd().let { t ->
                val word = words.firstOrNull { t.endsWith(it) }
                if (word != null) t.dropLast(word.length).trimEnd() else t.dropLast(1)
            })
            "ac" -> {
                result = null
                write("")
            }
            // Ans is inserted with its radix prefix so it means the same value in any mode.
            "ans" -> result?.let { write(text + if (it < 0) "Neg d${-it.toLong()}" else "d$it") }
            "exe" -> try {
                result = BaseN.evaluate(text, radix)
            } catch (e: CalcException) {
                error = e.kind.message
            }
            else -> write(text + k.insert)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                windowInsets = appBarInsets,
                title = { Text("Base-N", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        @Composable
        fun Display(modifier: Modifier) {
            Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ConnectedChoice(Radix.entries.map { it.label }, radix.ordinal) { i ->
                    // The number stays, written in the other base; half an expression goes.
                    val to = Radix.entries[i]
                    if (to != radix) {
                        val kept = typed?.let { BaseN.literal(it, to) }.orEmpty()
                        radix = to
                        write(kept)
                    }
                    error = null
                }
                InputLine(text, error, result?.let { BaseN.literal(it, radix) })
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Radix.entries.forEachIndexed { i, r -> RadixRow(r, last, chosen = r == radix, sure = typed != null || text.isBlank(), i) }
                }
            }
        }

        @Composable
        fun Keys(modifier: Modifier) {
            val gap = LocalKeypadLook.current.spacing
            SoundEffectOnInteraction(enabled = vm.prefs.keySound) {
                Column(modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (row in keyRows) {
                        Row(Modifier.weight(if (row.size == 6) 0.85f else 1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (k in row) {
                                KeyCap(k.style, { press(k) }, Modifier.weight(if (k.action == "exe") 2f else 1f).fillMaxHeight(), enabled = k.digit < radix.base) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        when (k.action) {
                                            "del" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete")
                                            else -> KeyText(k.label, LocalContentColor.current, k.style)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val fold = currentFold()
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val height = maxHeight
            if (fold.book || fold.tabletop) {
                // Half-folded: display on one half, keys on the other, nothing across the fold.
                HingeSplit(vertical = fold.book, hinge = fold.hinge, first = { Display(it) }) { m ->
                    Box(m, contentAlignment = Alignment.Center) { Keys(Modifier.widthIn(max = 640.dp).fillMaxSize()) }
                }
            } else if (maxWidth > height) {
                // Landscape: display beside the keys.
                Row(Modifier.fillMaxSize()) {
                    Display(Modifier.weight(1f).fillMaxHeight())
                    Keys(Modifier.weight(1.2f).widthIn(max = 640.dp).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Display(Modifier.weight(1f).widthIn(max = 640.dp).fillMaxWidth())
                    Keys(Modifier.widthIn(max = 560.dp).fillMaxWidth().height(min(height * 0.56f, 420.dp)))
                }
            }
        }
    }
}

/** What has been typed, with the cursor behind it, over the last answer; the end stays in sight. A mistake shakes it. */
@Composable
private fun InputLine(text: String, error: String?, answer: String?) {
    val scheme = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    LaunchedEffect(text, scroll.maxValue) { scroll.animateScrollTo(scroll.maxValue) }
    val container by animateColorAsState(if (error != null) scheme.errorContainer else scheme.surfaceContainerLow, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "input")
    Surface(shape = corner(28.dp), color = container, contentColor = if (error != null) scheme.onErrorContainer else scheme.onSurface, modifier = Modifier.fillMaxWidth().shaking(error)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text(text + "▏", style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Monospace, maxLines = 1, softWrap = false, modifier = Modifier.horizontalScroll(scroll))
            if (error != null) Text(error, style = MaterialTheme.typography.titleSmall)
            else if (answer != null) RollingText("Ans = $answer", style = MaterialTheme.typography.titleSmall, color = scheme.onSurfaceVariant)
        }
    }
}

/** The number in one base: the zeros in front stand back, and the base being typed in is large. A tap copies it. */
@Composable
private fun RadixRow(r: Radix, value: Int?, chosen: Boolean, sure: Boolean, index: Int) {
    val scheme = MaterialTheme.colorScheme
    val copy = rememberCopy()
    val container by animateColorAsState(if (chosen) scheme.primaryContainer else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "base")
    val content = if (chosen) scheme.onPrimaryContainer else scheme.onSurface
    val written = value?.let { BaseN.format(it, r).replace('-', '−') } ?: "0"
    // All of 32 bits do not fit on one line of a phone, so there are 16 to a line.
    val size by animateFloatAsState(if (r == Radix.BIN) (if (chosen) 17f else 14f) else if (chosen) 24f else 18f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "size")
    val strength by animateFloatAsState(if (value == null) 0.4f else if (sure) 1f else 0.6f, label = "sure")
    val shape = pressedStackShape(index, Radix.entries.size, chosen)
    Surface(shape = shape, color = container, contentColor = content, modifier = Modifier.fillMaxWidth().clip(shape).clickable(onClickLabel = "Copy", enabled = value != null) { copy(BaseN.literal(value ?: 0, r)) }) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(r.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
            Row(Modifier.weight(1f).graphicsLayer { alpha = strength }.clearAndSetSemantics { contentDescription = "${r.label} $written" }, horizontalArrangement = Arrangement.End) {
                val style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = size.sp, lineHeight = (size * 1.35f).sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
                val zeros = if (r == Radix.DEC) 0 else written.indexOfFirst { it != '0' && it != ' ' }.let { if (it < 0) written.length - 1 else it }
                if (r == Radix.BIN && written.length > 20) {
                    val lines = buildAnnotatedString {
                        withStyle(SpanStyle(color = content.copy(alpha = 0.4f))) { append(written.take(zeros)) }
                        append(written.drop(zeros))
                    }
                    Text(buildAnnotatedString { append(lines.subSequence(0, 19)); append("\n"); append(lines.subSequence(20, 39)) }, style = style)
                } else {
                    if (zeros > 0) Text(written.take(zeros), style = style, color = content.copy(alpha = 0.4f))
                    RollingText(written.drop(zeros), style = style, color = content)
                }
            }
        }
    }
}
