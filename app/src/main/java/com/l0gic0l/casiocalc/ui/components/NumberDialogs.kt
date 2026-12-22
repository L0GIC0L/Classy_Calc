package com.l0gic0l.casiocalc.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.formatNumberText
import com.l0gic0l.casiocalc.math.parseNumberText
import com.l0gic0l.casiocalc.ui.expressive.blockShape

/** What has been typed for each of the [labels], and whether it will do: every field a number and [problem] silent. */
internal class NumberEntry(val labels: List<String>, initial: List<Double?>, private val problem: (List<Double>) -> String? = { null }) {
    val texts = mutableStateListOf(*initial.map { it?.let(::formatNumberText) ?: "" }.toTypedArray())

    /** The numbers, or null while one of the fields is empty or unreadable. */
    val numbers: List<Double>? get() = texts.map { parseNumberText(it) ?: return null }

    /** What is wrong with the numbers as a whole. */
    val wrong: String? get() = numbers?.let(problem)

    fun unreadable(i: Int) = texts[i].isNotEmpty() && parseNumberText(texts[i]) == null
}

/** Asks for a number per label, [perRow] beside one another, and takes them only when [problem] has nothing to say about them. */
@Composable
fun NumberFieldsDialog(
    title: String,
    labels: List<String>,
    initial: List<Double?>,
    onDismiss: () -> Unit,
    perRow: Int = 1,
    problem: (List<Double>) -> String? = { null },
    onConfirm: (List<Double>) -> Unit,
) {
    val entry = remember { NumberEntry(labels, initial, problem) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        // With the keyboard open there may not be room for all of them.
        text = { NumberFields(entry, perRow, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(enabled = entry.numbers != null && entry.wrong == null, shapes = ButtonDefaults.shapes(), onClick = {
                entry.numbers?.let(onConfirm)
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

/** The fields of the dialog, apart from its window, in which a test cannot type. */
@Composable
internal fun NumberFields(entry: NumberEntry, perRow: Int, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val rows = entry.labels.indices.chunked(perRow)
        rows.forEachIndexed { r, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                row.forEachIndexed { c, i ->
                    NumberField(entry.labels[i], entry.texts[i], entry.unreadable(i), blockShape(r, rows.size, c, row.size), last = i == entry.labels.lastIndex, Modifier.weight(1f)) { entry.texts[i] = it }
                }
            }
        }
        val wrong = entry.wrong
        // The words stay while the line closes.
        var said by remember { mutableStateOf("") }
        if (wrong != null) said = wrong
        AnimatedVisibility(wrong != null) {
            Text(said, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp, top = 8.dp))
        }
    }
}

/** A number under its name. Everything in it is chosen when it gets the focus, so that typing replaces it. */
@Composable
private fun NumberField(label: String, text: String, wrong: Boolean, shape: Shape, last: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    var field by remember { mutableStateOf(TextFieldValue(text)) }
    LaunchedEffect(focused) { if (focused) field = field.copy(selection = TextRange(0, field.text.length)) }
    val container by animateColorAsState(if (wrong) scheme.errorContainer else scheme.surfaceContainerHighest, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "field")
    val content = if (wrong) scheme.onErrorContainer else scheme.onSurface
    Surface(
        shape = shape, color = container, contentColor = content, border = if (focused) BorderStroke(2.dp, scheme.primary) else null,
        modifier = modifier.pointerInput(Unit) { detectTapGestures { runCatching { focus.requestFocus() } } },
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (wrong) content else scheme.onSurfaceVariant, maxLines = 1, modifier = Modifier.clearAndSetSemantics {})
            BasicTextField(
                value = field,
                onValueChange = {
                    field = it
                    onChange(it.text)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.titleMedium.copy(color = content, fontWeight = FontWeight.Bold),
                cursorBrush = SolidColor(scheme.primary),
                interactionSource = interaction,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, autoCorrectEnabled = false, imeAction = if (last) ImeAction.Done else ImeAction.Next),
                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics {
                    contentDescription = label
                    if (wrong) error("Not a number")
                },
            )
        }
    }
}
