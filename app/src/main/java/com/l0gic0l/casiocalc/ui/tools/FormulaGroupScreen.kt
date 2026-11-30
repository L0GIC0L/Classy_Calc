package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.FormulaGroup

/** The sets in a group, each opening its own formula screen. */
@Composable
fun FormulaGroupScreen(group: FormulaGroup, onBack: () -> Unit, onOpen: (String) -> Unit) {
    ToolScaffold(group.title, onBack) { m ->
        ToolPage(m) {
            for (set in group.sets) {
                OutlinedCard(Modifier.fillMaxWidth().clickable { onOpen(set.id) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(set.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            set.relations.joinToString("  ·  ") { it.display },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
