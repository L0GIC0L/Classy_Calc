package com.l0gic0l.casiocalc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.formatNumberText
import com.l0gic0l.casiocalc.math.parseNumberText

/** Dialog with one text field per label; confirms only when every field is a number. */
@Composable
fun NumberFieldsDialog(
    title: String,
    labels: List<String>,
    initial: List<Double?>,
    onDismiss: () -> Unit,
    onConfirm: (List<Double>) -> Unit,
) {
    val texts = remember { mutableStateListOf(*initial.map { it?.let(::formatNumberText) ?: "" }.toTypedArray()) }
    val parsed = texts.map { parseNumberText(it) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { i, label ->
                    OutlinedTextField(
                        value = texts[i],
                        onValueChange = { texts[i] = it },
                        label = { Text(label) },
                        singleLine = true,
                        isError = texts[i].isNotEmpty() && parsed[i] == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = parsed.all { it != null }, onClick = {
                onConfirm(parsed.map { it!! })
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
