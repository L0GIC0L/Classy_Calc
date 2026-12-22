package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.DeviceNumber
import com.l0gic0l.casiocalc.math.tools.DeviceNumbers
import com.l0gic0l.casiocalc.math.tools.Explanation

@Composable
fun DeviceNumbersScreen(onBack: () -> Unit, initialQuery: String = "") {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val trimmed = query.trim()
    val isCode = trimmed.firstOrNull()?.isDigit() == true
    val explanations = if (isCode) DeviceNumbers.explain(trimmed) else emptyList()
    val matches = DeviceNumbers.search(trimmed)

    ToolScaffold("Device numbers", onBack) { m ->
        ToolPage(m) {
            val label = "Search by code or word"
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text(label) }, placeholder = { Text("e.g. 51G, 50/51N or lockout") },
                singleLine = true, keyboardOptions = KeyboardOptions(),
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
            )
            explanations.forEach { ExplanationCard(it) }
            if (matches.isEmpty() && explanations.isEmpty()) {
                Text("Nothing matches that. Try a number from 1 to 99 or a word such as relay.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (matches.isNotEmpty()) {
                Text(
                    if (trimmed.isEmpty()) "All device numbers" else "${matches.size} ${if (matches.size == 1) "device" else "devices"}",
                    style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                matches.forEach { DeviceRow(it) }
            }
        }
    }
}

@Composable
private fun ExplanationCard(e: Explanation) {
    val scheme = MaterialTheme.colorScheme
    val on = scheme.onSecondaryContainer
    Surface(shape = RoundedCornerShape(24.dp), color = scheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val d = e.device
            if (d != null) {
                Text("${d.number} ${d.name}", style = MaterialTheme.typography.titleMedium, color = on)
                Text(d.note, style = MaterialTheme.typography.bodyMedium, color = on)
            }
            e.suffixes.forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(it.code, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, color = on, modifier = Modifier.width(32.dp))
                    Text(it.meaning, style = MaterialTheme.typography.bodyMedium, color = on, modifier = Modifier.weight(1f))
                }
            }
            e.unknown?.let {
                Text(
                    if (d == null) "\"$it\" does not start with a device number from 1 to 99." else "\"$it\" is not a suffix this list knows.",
                    style = MaterialTheme.typography.bodyMedium, color = scheme.error,
                )
            }
        }
    }
}

@Composable
private fun DeviceRow(d: DeviceNumber) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Text(d.number.toString(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = scheme.primary, modifier = Modifier.width(32.dp))
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Text(d.note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}
