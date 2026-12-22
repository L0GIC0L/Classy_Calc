@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.tools.mainSymbol
import com.l0gic0l.casiocalc.ui.tools.mathText

/** Searches worth a try, for an empty field. */
internal val suggestions = listOf("loan", "BMI", "decibel", "dew point", "LED", "sunrise", "pH", "gear ratio", "tax", "wire gauge", "orbit", "tip")

/** What the query finds, or something to search for while it is empty. */
@Composable
internal fun MenuResults(query: String, onSuggestion: (String) -> Unit, onOpen: (String) -> Unit) {
    val hits = remember(query) { searchMenu(query) }
    val list = rememberLazyListState()
    LaunchedEffect(query) { list.scrollToItem(0) }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        when {
            query.isBlank() -> Suggestions(onSuggestion)
            hits.isEmpty() -> NothingFound(query)
            else -> LazyColumn(
                state = list,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            ) {
                itemsIndexed(hits, key = { _, h -> h.route }) { i, hit ->
                    HitRow(hit, i, hits.size, Modifier.animateItem(placementSpec = MaterialTheme.motionScheme.fastSpatialSpec())) { onOpen(hit.route) }
                }
            }
        }
    }
}

@Composable
private fun HitRow(hit: Hit, index: Int, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val app = when (hit) {
        is Hit.App -> hit.app
        is Hit.Set -> hit.app
    }
    val colours = menuColours(app.section, subApps.indexOf(app))
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = pressedStackShape(index, count, pressed),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 68.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            when (hit) {
                is Hit.App -> ShapeBadge(app.icon, badgeOf(app), colours.strong, colours.onStrong, size = 44.dp, active = pressed)
                is Hit.Set -> Box(
                    Modifier.size(44.dp).background(colours.container, rememberMorphingShape(if (pressed) Badge.COOKIE.active else Badge.COOKIE.rest)).padding(7.dp).clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        mathText(mainSymbol(hit.set)), color = colours.onContainer, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 17.sp, stepSize = 1.sp),
                    )
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(hit.title, style = MaterialTheme.typography.titleMedium)
                Text(hit.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Suggestions(onPick: (String) -> Unit) {
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Search by name, formula or quantity", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEachIndexed { i, s ->
                val colours = menuColours(Section.entries[i % (Section.entries.size - 1)])
                Surface(onClick = { onPick(s) }, shape = corner(20.dp), color = colours.container, contentColor = colours.onContainer) {
                    Text(s, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
                }
            }
        }
    }
}

@Composable
private fun NothingFound(query: String) {
    Column(Modifier.fillMaxWidth().padding(top = 56.dp, start = 24.dp, end = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ShapeBadge(Icons.Default.SearchOff, Badge.PUFFY, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, size = 96.dp)
        Text("Nothing matches “${query.trim()}”", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
    }
}
