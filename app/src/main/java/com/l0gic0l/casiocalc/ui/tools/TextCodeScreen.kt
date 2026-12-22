@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.TextCodes
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlinx.coroutines.delay

/** A text in every code the app knows, and a code turned back into text. */
@Composable
fun TextCodeScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "textcodes", "text" to "Hello 123", "code" to "48 65 6C 6C 6F")
    ToolScreen("Text codes", onBack, form, listOf("Write", "Read"), initialTab) { tab ->
        if (tab == 0) {
            val text = form["text"]
            ToolEntries(form, Entry("text", "Text", "Type anything", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Sentences, lines = 3))
            if (text.isBlank()) return@ToolScreen
            val morse = TextCodes.codes.first { it.name == "Morse" }.encode(text)
            if ('.' in morse || '-' in morse) MorseLamp(morse)
            SectionTitle("In other words")
            AnswerLines(TextCodes.codes.map { Line(it.name, it.encode(text).ifEmpty { "None of these characters has a code" }, it.note) }, code = true)
        } else {
            val code = form["code"]
            ToolEntries(form, Entry("code", "Code", "Hex, binary, Morse, Base64 …", keyboard = KeyboardType.Text, lines = 3))
            if (code.isBlank()) return@ToolScreen
            val read = TextCodes.codes.mapNotNull { c -> c.decode?.invoke(code)?.takeIf { it.isNotEmpty() }?.let { c.name to it } }
            // ROT13 makes something of anything, so on its own it is no sign of a match.
            val sure = read.filter { it.first != "ROT13" }
            val shifted = read.filter { it.first == "ROT13" && code.none(Char::isDigit) }
            if (sure.isNotEmpty()) {
                AnswerCard("Read as ${sure[0].first.replaceFirstChar { it.lowercase() }.replace("rOT", "ROT").replace("uRL", "URL")}", sure[0].second)
                if (sure.size + shifted.size > 1) SectionTitle("It also fits")
            } else {
                ToolNote("It does not fit any code this screen can read, unless it is ROT13, which fits everything.")
            }
            AnswerLines((sure.drop(1) + shifted).map { (name, text) -> Line(name, text) })
        }
    }
}

// Slow enough to stay under three flashes a second, the limit for people with photosensitive epilepsy.
private const val UNIT = 200L

/** A lamp that sends the message in Morse, with the signs lighting up as they go out. */
@Composable
private fun MorseLamp(code: String) {
    val scheme = MaterialTheme.colorScheme
    var sending by remember(code) { mutableStateOf(false) }
    var lit by remember(code) { mutableStateOf(false) }
    var sent by remember(code) { mutableIntStateOf(0) }
    LaunchedEffect(code, sending) {
        lit = false
        sent = 0
        if (!sending) return@LaunchedEffect
        delay(2 * UNIT)
        code.forEachIndexed { i, c ->
            sent = i + 1
            // Every sign ends with one unit of dark, so a gap of three between letters needs two more, and one of seven between words six.
            if (c == '.' || c == '-') {
                lit = true
                delay(if (c == '.') UNIT else 3 * UNIT)
                lit = false
                delay(UNIT)
            } else {
                delay(2 * UNIT)
            }
        }
        delay(2 * UNIT)
        sending = false
    }
    val glow by animateColorAsState(if (lit) Color(0xFFFFD54F) else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.fastEffectsSpec(), label = "lamp")
    Surface(shape = corner(28.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = rememberMorphingShape(if (lit) MaterialShapes.Sunny else MaterialShapes.Circle), color = glow, modifier = Modifier.size(64.dp)) { Box(Modifier) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Morse lamp", style = MaterialTheme.typography.titleMedium)
                val signs = buildAnnotatedString {
                    val done = if (sending) sent else 0
                    withStyle(SpanStyle(color = scheme.primary, fontWeight = FontWeight.Bold)) { append(code.take(done)) }
                    append(code.drop(done))
                }
                // The signs being sent stay in view in a long message.
                Text(if (sending && sent > 40) signs.subSequence(sent - 40, signs.length) else signs, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalIconButton(onClick = { sending = !sending }) {
                Icon(if (sending) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = if (sending) "Stop" else "Send in Morse")
            }
        }
    }
}
