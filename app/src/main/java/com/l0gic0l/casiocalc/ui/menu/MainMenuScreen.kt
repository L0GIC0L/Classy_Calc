package com.l0gic0l.casiocalc.ui.menu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.data.MenuLayout
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.ui.adaptive.currentFold
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.effects.MenuBackdrop
import com.l0gic0l.casiocalc.ui.effects.particleTouch
import com.l0gic0l.casiocalc.ui.effects.rememberParticleState
import com.l0gic0l.casiocalc.ui.motion.pressScale
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One heading of the menu with the tiles under it: a section, or the favourites. */
private class MenuGroup(val key: String, val title: String?, val section: Section, val apps: List<SubApp>)

/** One cell of the grid: a heading across the whole width, or a tile. */
private sealed interface Cell {
    val key: String

    class Heading(val group: MenuGroup) : Cell {
        override val key get() = group.key + HEADING
    }

    class Tile(val group: MenuGroup, val app: SubApp, val number: String, val index: Int) : Cell {
        override val key get() = group.key + "/" + app.id
    }
}

private const val HEADING = "/"
private const val FAVOURITES = "favourites"

/** Items of the grid before the first cell: the header and the row of section chips. */
private const val LEADING = 2

/**
 * The home screen: a large title over a moving background, then one tile per sub-app under a heading
 * for each section. The search covers every calculator, also those inside a group. A long press on a
 * tile pins or hides it, which [onPrefs] stores.
 * [status] is a one-line summary of the current set-up, shown under the title.
 */
@Composable
fun MainMenuScreen(
    prefs: UiPrefs = UiPrefs(),
    status: String? = null,
    onPrefs: ((UiPrefs) -> UiPrefs) -> Unit = {},
    onOpen: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val grid = rememberLazyGridState()
    // Null while the search is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = query != null) { query = null }
    // Tiles fly in once per launch, not every time you come back to the menu.
    var introPlayed by rememberSaveable { mutableStateOf(prefs.reduceMotion) }
    LaunchedEffect(Unit) {
        delay(800)
        introPlayed = true
    }
    val particles = rememberParticleState()
    val density = LocalDensity.current
    // The small title takes over once the large one has scrolled away; the bar gets a colour once the chips are under it.
    val titleGone by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 || grid.firstVisibleItemScrollOffset > with(density) { 72.dp.toPx() } } }
    val stuck by remember { derivedStateOf { grid.firstVisibleItemIndex > 0 } }
    val searching = query != null
    val barColour by animateColorAsState(if (stuck && !searching) scheme.surfaceContainer else Color.Transparent, label = "menuBar")

    // The touch watcher sits on the parent: the Scaffold in front would hide touches from the field itself.
    Box(Modifier.fillMaxSize().background(scheme.background).particleTouch(particles, enabled = prefs.showHomeParticles)) {
        MenuBackdrop(prefs.menuBackground, particles, Modifier.fillMaxSize())
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                AnimatedContent(searching, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "menuBar") { open ->
                    if (open) {
                        MenuSearchBar(query.orEmpty(), onChange = { query = it }, onClose = { query = null })
                    } else {
                        MenuBar(titleGone, barColour, onSearch = { query = "" }, onSettings = { onOpen("settings") })
                    }
                }
            },
        ) { padding ->
            val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
            AnimatedContent(
                searching,
                transitionSpec = {
                    val down = if (targetState) 1 else -1
                    (slideInVertically(spatial) { down * it / 12 } + fadeIn()) togetherWith fadeOut()
                },
                modifier = Modifier.padding(padding).fillMaxSize(),
                label = "menu",
            ) { open ->
                if (open) {
                    MenuResults(query.orEmpty(), onSuggestion = { query = it }, onOpen = onOpen)
                } else {
                    MenuGrid(prefs, status, grid, barColour, animate = !introPlayed, onPrefs = onPrefs, onSearch = { query = "" }, onOpen = onOpen) {
                        if (prefs.showHomeParticles) particles.burst(with(density) { 60.dp.toPx() }, with(density) { 130.dp.toPx() })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuBar(titleGone: Boolean, colour: Color, onSearch: () -> Unit, onSettings: () -> Unit) {
    val alpha by animateFloatAsState(if (titleGone) 1f else 0f, label = "menuTitle")
    val pop = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    TopAppBar(
        // Hidden from TalkBack while the large title is on the screen.
        title = { Text("Classy Calc", Modifier.graphicsLayer { this.alpha = alpha }) },
        windowInsets = appBarInsets,
        actions = {
            // The large search field is still on the screen at first.
            AnimatedVisibility(titleGone, enter = scaleIn(pop) + fadeIn(), exit = scaleOut(pop) + fadeOut()) {
                IconButton(onClick = onSearch) { Icon(Icons.Default.Search, contentDescription = "Search") }
            }
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = colour, scrolledContainerColor = colour),
    )
}

@Composable
private fun MenuGrid(
    prefs: UiPrefs,
    status: String?,
    grid: LazyGridState,
    barColour: Color,
    animate: Boolean,
    onPrefs: ((UiPrefs) -> UiPrefs) -> Unit,
    onSearch: () -> Unit,
    onOpen: (String) -> Unit,
    onMark: () -> Unit,
) {
    // Landscape phones get a smaller header, and chips that scroll away, so two rows of tiles fit.
    val window = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    val short = with(density) { window.height.toDp() } < 480.dp
    val groups = remember(prefs.hiddenApps, prefs.favourites) { menuGroups(prefs) }
    val cells = remember(groups) { menuCells(groups) }
    // Half-folded like a book, an even number of columns keeps a gap on the fold.
    val book = currentFold().book
    val columns = when (prefs.menuLayout) {
        // 104dp gives the calculator's three columns on phones and more on wide screens.
        MenuLayout.TILES -> if (book) GridCells.Fixed(6) else GridCells.Adaptive(104.dp)
        MenuLayout.COMPACT -> if (book) GridCells.Fixed(8) else GridCells.Adaptive(76.dp)
        MenuLayout.LIST -> if (book) GridCells.Fixed(2) else GridCells.Adaptive(320.dp)
    }
    val gap = when (prefs.menuLayout) {
        MenuLayout.TILES -> 12.dp
        MenuLayout.COMPACT -> 8.dp
        MenuLayout.LIST -> 6.dp
    }
    val scope = rememberCoroutineScope()
    val chipsHeight = with(density) { 56.dp.roundToPx() }
    val current by remember(cells) {
        derivedStateOf {
            // The first cell below the chips, whose key starts with its group's.
            val under = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index >= LEADING && it.offset.y + it.size.height > chipsHeight }
            (under?.key as? String)?.substringBefore('/')
        }
    }
    val placement = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()

    LazyVerticalGrid(
        state = grid,
        columns = columns,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(gap),
        verticalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Header(status, short, onSearch = onSearch, onStatus = { onOpen("settings") }, onMark = onMark)
        }
        val chips: @Composable () -> Unit = {
            SectionChips(groups, current, barColour) { key ->
                val index = LEADING + cells.indexOfFirst { it.key == key + HEADING }
                // Land just under the chips.
                scope.launch { grid.animateScrollToItem(index, if (short) 0 else -chipsHeight) }
            }
        }
        if (short) item(key = "chips", span = { GridItemSpan(maxLineSpan) }) { chips() } else stickyHeader(key = "chips") { chips() }
        items(cells, key = { it.key }, span = { if (it is Cell.Heading) GridItemSpan(maxLineSpan) else GridItemSpan(1) }, contentType = { it is Cell.Heading }) { cell ->
            when (cell) {
                is Cell.Heading -> MenuHeading(cell.group, Modifier.animateItem(placementSpec = placement))
                is Cell.Tile -> MenuTile(
                    app = cell.app,
                    number = if (prefs.menuNumbers) cell.number else "",
                    index = cell.index,
                    prefs = prefs,
                    animate = animate,
                    short = short,
                    onPrefs = onPrefs,
                    onClick = { onOpen(cell.app.route) },
                    modifier = Modifier.animateItem(placementSpec = placement),
                )
            }
        }
    }
}

/** The favourites first, then every section that still has a visible tile. */
private fun menuGroups(prefs: UiPrefs): List<MenuGroup> = buildList {
    val visible = visibleSubApps(prefs.hiddenApps)
    val pinned = prefs.favourites.mapNotNull { id -> visible.firstOrNull { it.id == id } }
    if (pinned.isNotEmpty()) add(MenuGroup(FAVOURITES, "Favourites", Section.CALCULATOR, pinned))
    for (section in Section.entries) {
        val apps = visible.filter { it.section == section }
        if (apps.isNotEmpty()) add(MenuGroup(section.name, section.title, section, apps))
    }
}

private fun menuCells(groups: List<MenuGroup>): List<Cell> = buildList {
    var number = 0
    for (g in groups) {
        if (g.title != null) add(Cell.Heading(g))
        g.apps.forEachIndexed { i, app ->
            // A favourite is a second copy of its tile, so it takes no number.
            add(Cell.Tile(g, app, if (g.key == FAVOURITES) "" else menuNumber(number++), i))
        }
    }
}

@Composable
private fun MenuHeading(group: MenuGroup, modifier: Modifier) {
    Row(modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val colour = menuColours(group.section).strong
        if (group.key == FAVOURITES) {
            Icon(Icons.Default.Star, contentDescription = null, tint = colour, modifier = Modifier.padding(end = 6.dp).size(20.dp))
        }
        Text(
            group.title.orEmpty(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colour,
            modifier = Modifier.semantics { heading() },
        )
    }
}

/** The mark, the title, the set-up in one line and the search field. */
@Composable
private fun Header(status: String?, short: Boolean, onSearch: () -> Unit, onStatus: () -> Unit, onMark: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = if (short) 0.dp else 8.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            LivingMark(if (short) 52.dp else 84.dp, onTap = onMark)
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(
                    "Classy Calc",
                    style = if (short) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (status != null) {
                    val interaction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onStatus,
                        interactionSource = interaction,
                        shape = corner(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(top = 6.dp).pressScale(interaction),
                    ) { Text(status, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) }
                }
            }
            if (short) SearchPill(onSearch, Modifier.widthIn(max = 360.dp).weight(1f))
        }
        if (!short) SearchPill(onSearch, Modifier.padding(top = 18.dp).widthIn(max = 560.dp).fillMaxWidth())
    }
}

/** Looks like a search field and opens the search. */
@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = corner(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.pressScale(interaction, 0.97f),
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, contentDescription = null)
            Spacer(Modifier.width(14.dp))
            Text("Search $calculatorCount calculators", style = MaterialTheme.typography.bodyLarge, maxLines = 1)
        }
    }
}

/** One chip per group, which scrolls the menu to it. The chip of the group on the screen turns into a pill. */
@Composable
private fun SectionChips(groups: List<MenuGroup>, current: String?, background: Color, onJump: (String) -> Unit) {
    val scroll = rememberScrollState()
    Row(
        Modifier.fillMaxWidth().background(background).horizontalScroll(scroll).heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (g in groups) {
            val title = g.title ?: continue
            val here = g.key == current
            val colours = menuColours(g.section)
            val container by animateColorAsState(if (here) colours.strong else colours.container, MaterialTheme.motionScheme.fastEffectsSpec(), label = "chip")
            val content by animateColorAsState(if (here) colours.onStrong else colours.onContainer, MaterialTheme.motionScheme.fastEffectsSpec(), label = "chipText")
            val round by animateDpAsState(if (here) 20.dp else 10.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chipShape")
            val side by animateDpAsState(if (here) 20.dp else 14.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chipWidth")
            Surface(onClick = { onJump(g.key) }, shape = corner(round.coerceAtLeast(0.dp)), color = container, contentColor = content) {
                Row(Modifier.heightIn(min = 40.dp).padding(horizontal = side.coerceAtLeast(0.dp)), verticalAlignment = Alignment.CenterVertically) {
                    if (g.key == FAVOURITES) Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                    Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
    }
}
