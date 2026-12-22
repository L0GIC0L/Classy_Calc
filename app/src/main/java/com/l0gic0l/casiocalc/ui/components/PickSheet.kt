package com.l0gic0l.casiocalc.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.ui.expressive.ConnectedChoice
import com.l0gic0l.casiocalc.ui.expressive.TabPages
import com.l0gic0l.casiocalc.ui.motion.pressScale
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlinx.coroutines.launch

/** Something a sheet offers: its [title], what it does or holds in [note], and whether it holds anything ([filled]). */
class Pick(val title: String, val note: String? = null, val filled: Boolean = true, val onPick: () -> Unit)

/** One page of a sheet: its short [name] on the tab, its [title] in full, and its [picks], at least [cell] wide. */
class PickPage(val name: String, val title: String, val picks: List<Pick>, val cell: Dp = 104.dp)

/** A sheet of things to pick from, with a tab for each of its [pages]. It slides away once something has been picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickSheet(title: String, pages: List<PickPage>, onDismiss: () -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        PickPages(title, pages) { pick ->
            if (!picked) {
                picked = true
                pick.onPick()
                scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
            }
        }
    }
}

/** What the sheet shows, apart from its window. */
@Composable
internal fun PickPages(title: String, pages: List<PickPage>, onPick: (Pick) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.alignByBaseline())
            Crossfade(pages[tab].title, Modifier.alignByBaseline(), animationSpec = fade, label = "page") {
                Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (pages.size in 2..4) ConnectedChoice(pages.map { it.name }, tab, Modifier.padding(horizontal = 16.dp)) { tab = it }
        else if (pages.size > 4) SheetTabs(pages.map { it.name }, tab) { tab = it }
        // As high for every page, so that the tabs stay under the finger.
        val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
        TabPages(tab, Modifier.height(min(400.dp, height * 0.5f))) { t ->
            val page = pages[t]
            LazyVerticalGrid(
                columns = GridCells.Adaptive(page.cell),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize(),
            ) { items(page.picks) { PickCell(it) { onPick(it) } } }
        }
    }
}

/** More tabs than fit beside one another; the chosen one scrolls into sight. */
@Composable
private fun SheetTabs(names: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        names.forEachIndexed { i, name ->
            val chosen = i == selected
            val view = remember { BringIntoViewRequester() }
            LaunchedEffect(chosen) { if (chosen) view.bringIntoView() }
            ToggleButton(
                checked = chosen, onCheckedChange = { onSelect(i) },
                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.bringIntoViewRequester(view).semantics {
                    role = Role.Tab
                    this.selected = chosen
                },
            ) { Text(name, style = MaterialTheme.typography.labelLarge) }
        }
    }
}

/** Something to pick. Its corners tighten under the finger; what holds nothing yet is paler. */
@Composable
private fun PickCell(pick: Pick, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val round by animateDpAsState(if (pressed) 28.dp else 16.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pick")
    Surface(
        onClick = onClick,
        shape = corner(round.coerceAtLeast(0.dp)),
        color = if (pick.filled) scheme.secondaryContainer else scheme.surfaceContainerHigh,
        contentColor = if (pick.filled) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).pressScale(interaction),
    ) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(pick.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (pick.note != null) {
                Text(pick.note, style = MaterialTheme.typography.labelSmall, lineHeight = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, color = LocalContentColor.current.copy(alpha = 0.8f))
            }
        }
    }
}
