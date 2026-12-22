package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.DeviceNumber
import com.l0gic0l.casiocalc.math.tools.DeviceNumbers
import com.l0gic0l.casiocalc.math.tools.Explanation
import com.l0gic0l.casiocalc.ui.components.barRoom
import com.l0gic0l.casiocalc.ui.expressive.RollingText
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.expressive.stackShape
import com.l0gic0l.casiocalc.ui.theme.corner

/** The device numbers of relay schemes, searched by a word or read out of a code such as 50/51N. */
@Composable
fun DeviceNumbersScreen(onBack: () -> Unit, initialQuery: String = "") {
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    val text = query.trim()
    val explanations = remember(text) { if (text.firstOrNull()?.isDigit() == true) DeviceNumbers.explain(text) else emptyList() }
    val matches = remember(text) { DeviceNumbers.search(text) }

    ToolScaffold("Device numbers", onBack) { m ->
        Box(m.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 720.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + barRoom),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                item(key = "search") {
                    EntryRow(Entry("search", "Search by code or word", "51G, 50/51N or lockout", keyboard = KeyboardType.Text), query, corner(24.dp)) { query = it }
                }
                itemsIndexed(explanations, key = { i, _ -> "part$i" }) { _, e -> ExplanationCard(e, Modifier.padding(top = 12.dp).animateItem()) }
                if (matches.isEmpty() && explanations.isEmpty()) {
                    item(key = "none") {
                        NothingYet(Icons.Default.SearchOff, "Nothing matches that. Try a number from 1 to 99 or a word such as relay.", Modifier.padding(top = 24.dp).animateItem())
                    }
                }
                // A code that names one device has said everything on its card already.
                val listed = if (explanations.any { it.device != null }) emptyList() else matches
                if (listed.isNotEmpty()) {
                    item(key = "count") {
                        SectionTitle(if (text.isEmpty()) "All device numbers" else "${listed.size} ${if (listed.size == 1) "device" else "devices"}", Modifier.padding(top = 12.dp, bottom = 6.dp).animateItem())
                    }
                    itemsIndexed(listed, key = { _, d -> d.number }) { i, d -> DeviceRow(d, stackShape(i, listed.size), Modifier.animateItem()) }
                }
            }
        }
    }
}

/** One part of a code: its number on a large badge, what the device does, and the letters after the number. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExplanationCard(e: Explanation, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val d = e.device
    if (d == null) {
        Box(modifier) { ToolNote("“${e.unknown}” does not start with a device number from 1 to 99.", wrong = true) }
        return
    }
    val on = scheme.onPrimaryContainer
    Surface(shape = corner(32.dp), color = scheme.primaryContainer, contentColor = on, modifier = modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                // The badge takes another shape for another number.
                val shape = rememberMorphingShape(listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Cookie6Sided, MaterialShapes.Sunny)[d.number % 4])
                Box(Modifier.size(76.dp).background(scheme.primary, shape), contentAlignment = Alignment.Center) {
                    RollingText("${d.number}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = scheme.onPrimary)
                }
                Text(d.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Text(d.note, style = MaterialTheme.typography.bodyLarge)
            for (s in e.suffixes) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = corner(10.dp), color = on.copy(alpha = 0.12f), contentColor = on) {
                        Text(s.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 44.dp).padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                    Text(s.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            e.unknown?.let { ToolNote("“$it” is not a suffix this list knows.", wrong = true) }
        }
    }
}

@Composable
private fun DeviceRow(d: DeviceNumber, shape: Shape, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = shape, color = scheme.surfaceContainer, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(scheme.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text("${d.number}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.onSecondaryContainer)
            }
            Column(Modifier.weight(1f)) {
                Text(d.name, style = MaterialTheme.typography.titleMedium)
                Text(d.note, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
    }
}
