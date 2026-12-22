@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.settings

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.components.SearchBar
import com.l0gic0l.casiocalc.ui.components.SearchPill
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import com.l0gic0l.casiocalc.ui.components.barRoom
import com.l0gic0l.casiocalc.ui.components.bottomInsets
import com.l0gic0l.casiocalc.ui.components.pagePadding
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.expressive.Stack
import com.l0gic0l.casiocalc.ui.expressive.arriving
import com.l0gic0l.casiocalc.ui.expressive.pressedStackShape
import com.l0gic0l.casiocalc.ui.menu.Section
import com.l0gic0l.casiocalc.ui.menu.menuColours
import com.l0gic0l.casiocalc.ui.menu.subApps
import com.l0gic0l.casiocalc.ui.menu.turnedColours
import com.l0gic0l.casiocalc.ui.tools.ToolPage
import com.l0gic0l.casiocalc.ui.tools.ToolScaffold
import com.l0gic0l.casiocalc.ui.tools.roomForLargeTitle
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The pages of Settings and a search through every setting. [onOpen] opens a page by its id. */
@Composable
fun SettingsScreen(vm: CalcViewModel, onBack: () -> Unit, onOpen: (String) -> Unit = {}) {
    // Null while the search is closed.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = query != null) { query = null }
    SettingsFrame(vm) { pages, messages ->
        AnimatedContent(query != null, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "settings") { searching ->
            if (searching) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(messages) },
                    topBar = { SearchBar(query.orEmpty(), "Search settings", onChange = { query = it }, onClose = { query = null }) },
                ) { padding -> FoundSettings(pages, query.orEmpty(), Modifier.pagePadding(padding)) }
            } else {
                ToolScaffold("Settings", onBack, messages = messages) { m ->
                    ToolPage(m) {
                        SearchPill("Search settings", { query = "" }, Modifier.fillMaxWidth())
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            pages.forEachIndexed { i, page -> PageRow(page, i, pages.size, Modifier.arriving(i)) { onOpen(page.id) } }
                        }
                    }
                }
            }
        }
    }
}

/** One page of Settings. On a phone its preview stays put while the settings scroll below it; on a wide screen it stands beside them. */
@Composable
fun SettingsPageScreen(vm: CalcViewModel, id: String, onBack: () -> Unit) {
    SettingsFrame(vm) { pages, messages ->
        val page = pages.firstOrNull { it.id == id } ?: return@SettingsFrame
        val tall = roomForLargeTitle()
        ToolScaffold(page.title, onBack, messages = messages) { m ->
            BoxWithConstraints(m.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val preview = page.preview
                when {
                    preview != null && maxWidth >= 700.dp -> Row(Modifier.widthIn(max = 1100.dp)) {
                        Box(Modifier.weight(0.42f).verticalScroll(rememberScrollState()).windowInsetsPadding(bottomInsets).padding(start = 16.dp, bottom = 16.dp)) { preview() }
                        PageRows(page, Modifier.weight(0.58f))
                    }
                    preview != null && tall -> Column {
                        Box(Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp).padding(bottom = 4.dp).align(Alignment.CenterHorizontally)) { preview() }
                        PageRows(page, Modifier.weight(1f))
                    }
                    else -> PageRows(page, Modifier, preview)
                }
            }
        }
    }
}

@Composable
private fun PageRows(page: SettingPage, modifier: Modifier, first: (@Composable () -> Unit)? = null) {
    CompositionLocalProvider(LocalPageColours provides turnedColours(page.turn)) {
        ToolPage(modifier) {
            first?.invoke()
            page.groups.forEachIndexed { i, group ->
                Column(Modifier.arriving(i)) {
                    if (group.title != null) SectionTitle(group.title, Modifier.padding(bottom = 8.dp))
                    SettingStack(group.rows)
                }
            }
        }
    }
}

@Composable
private fun SettingStack(rows: List<SettingRow>) = Stack(rows) { row, shape ->
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) { row.content() }
}

/** A page in the list: its badge changes shape while it is pressed. */
@Composable
private fun PageRow(page: SettingPage, index: Int, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val colours = turnedColours(page.turn)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = pressedStackShape(index, count, pressed),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.heightIn(min = 84.dp).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ShapeBadge(page.icon, pageBadges[index % pageBadges.size], colours.strong, colours.onStrong, size = 54.dp, active = pressed)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(page.title, style = MaterialTheme.typography.titleLarge)
                Text(page.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val pageBadges = listOf(Badge.COOKIE, Badge.FLOWER, Badge.PUFFY, Badge.CLOVER, Badge.SUNNY, Badge.GEM)

/** Every setting whose name or description has all the words of [query], ready to change on the spot. */
@Composable
private fun FoundSettings(pages: List<SettingPage>, query: String, modifier: Modifier) {
    val found = findSettings(pages, query)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (query.isNotBlank() && found.isEmpty()) {
            Text("Nothing matches “${query.trim()}”", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 56.dp, start = 24.dp, end = 24.dp))
        }
        LazyColumn(Modifier.widthIn(max = 720.dp).fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp + barRoom), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(found, key = { it.first.id }) { (page, rows) ->
                CompositionLocalProvider(LocalPageColours provides turnedColours(page.turn)) {
                    Column(Modifier.animateItem()) {
                        SectionTitle(page.title, Modifier.padding(bottom = 8.dp))
                        SettingStack(rows)
                    }
                }
            }
        }
    }
}

internal fun findSettings(pages: List<SettingPage>, query: String): List<Pair<SettingPage, List<SettingRow>>> {
    val words = query.trim().lowercase().split(' ').filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return pages.map { page ->
        page to page.groups.flatMap { it.rows }.filter { row ->
            // British and American spellings of colour both find it.
            val text = "${row.title} ${row.words} ${page.title}".lowercase().let { "$it ${it.replace("colour", "color")}" }
            words.all { it in text }
        }
    }.filter { it.second.isNotEmpty() }
}

/** The dialogs, file pickers and messages that rows on any page can ask for, round [content]. */
@Composable
private fun SettingsFrame(vm: CalcViewModel, content: @Composable (List<SettingPage>, SnackbarHostState) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { SnackbarHostState() }
    var confirm by rememberSaveable { mutableStateOf<Confirm?>(null) }
    var menuApps by rememberSaveable { mutableStateOf(false) }
    var startApp by rememberSaveable { mutableStateOf(false) }

    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { messages.showSnackbar(if (write(context, uri, vm.backup())) "Backup saved" else "Could not save the backup") }
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = read(context, uri)
            val before = vm.backup()
            when {
                text == null -> messages.showSnackbar("Could not read that file")
                !vm.restore(text) -> messages.showSnackbar("That is not a Classy Calc backup")
                messages.showSnackbar("Backup restored", actionLabel = "Undo") == SnackbarResult.ActionPerformed -> vm.restore(before)
            }
        }
    }
    val version = remember {
        @Suppress("DEPRECATION")
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    val actions = remember {
        SettingsActions(
            confirm = { confirm = it },
            menuApps = { menuApps = true },
            startApp = { startApp = true },
            backUp = { saveFile.launch("classy-calc-${LocalDate.now()}.json") },
            // Some file managers do not know a backup is JSON, so it asks for any file.
            restore = { openFile.launch(arrayOf("*/*")) },
        )
    }
    content(settingsPages(vm, actions, version), messages)

    if (menuApps) MenuAppsDialog(vm) { menuApps = false }
    if (startApp) StartAppDialog(vm) { startApp = false }
    confirm?.let { c ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            icon = { Icon(Icons.Default.RestartAlt, contentDescription = null) },
            title = { Text(c.title) },
            text = { Text(c.text) },
            confirmButton = {
                TextButton(shapes = ButtonDefaults.shapes(), onClick = {
                    when (c) {
                        Confirm.MEMORY -> vm.resetMemory()
                        Confirm.HISTORY -> vm.clearHistory()
                        Confirm.INPUTS -> vm.clearInputs()
                        Confirm.SETTINGS -> {
                            vm.updateSettings { Settings() }
                            vm.updatePrefs { UiPrefs() }
                        }
                    }
                    confirm = null
                }) { Text(c.button) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
        )
    }
}

private suspend fun write(context: Context, uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    // "wt" empties a file that is being replaced, so nothing of a longer one is left at its end.
    runCatching { context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) } }.isSuccess
}

/** The text of the file, or null when it cannot be read or is far too large to be a backup. */
private suspend fun read(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)!!.use { stream ->
            val limit = 8_000_000
            val bytes = stream.readNBytesCompat(limit + 1)
            if (bytes.size > limit) null else bytes.decodeToString()
        }
    }.getOrNull()
}

/** [java.io.InputStream.readNBytes] is not in Android before 13. */
private fun java.io.InputStream.readNBytesCompat(count: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (out.size() < count) {
        val n = read(buffer, 0, minOf(buffer.size, count - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
    }
    return out.toByteArray()
}

/** Which screen the app opens on: the menu, or any sub-app. */
@Composable
private fun StartAppDialog(vm: CalcViewModel, onClose: () -> Unit) {
    val current = vm.prefs.startId
    fun pick(id: String) {
        vm.updatePrefs { it.startingOn(id) }
        onClose()
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Open the app on") },
        text = {
            LazyColumn(Modifier.selectableGroup()) {
                item { StartOption("Main menu", current.isEmpty()) { pick("") } }
                items(subApps.filter { it.section != Section.SYSTEM }) { app -> StartOption(app.title, app.id == current) { pick(app.id) } }
            }
        },
        confirmButton = { TextButton(onClick = onClose, shapes = ButtonDefaults.shapes()) { Text("Cancel") } },
    )
}

@Composable
private fun StartOption(title: String, chosen: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(chosen, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(chosen, onClick = null)
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
    }
}

/** Full-screen list of the sub-apps, for choosing what the main menu shows and what it shows first. */
@Composable
private fun MenuAppsDialog(vm: CalcViewModel, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { MenuAppsContent(vm, onClose) }
    }
}

/** The dialog's page, apart from its window so a screenshot test can show it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MenuAppsContent(vm: CalcViewModel, onClose: () -> Unit) {
    val p = vm.prefs
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                windowInsets = appBarInsets,
                title = { Text("Sub-apps on the menu") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } },
            )
        },
    ) { padding ->
        ToolPage(Modifier.pagePadding(padding)) {
            for (section in Section.entries) {
                val title = section.title ?: continue
                CompositionLocalProvider(LocalPageColours provides menuColours(section)) {
                    Column {
                        SectionTitle(title, Modifier.padding(bottom = 8.dp))
                        Stack(subApps.filter { it.section == section }) { app, shape ->
                            Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) {
                                        SwitchRow(app.title, null, app.icon, app.id !in p.hiddenApps) { on ->
                                            vm.updatePrefs { it.copy(hiddenApps = if (on) it.hiddenApps - app.id else it.hiddenApps + app.id) }
                                        }
                                    }
                                    val starred = app.id in p.favourites
                                    IconToggleButton(starred, onCheckedChange = { on -> vm.updatePrefs { it.copy(favourites = if (on) it.favourites + app.id else it.favourites - app.id) } }) {
                                        Icon(
                                            if (starred) Icons.Default.Star else Icons.Default.StarBorder,
                                            contentDescription = "${app.title} in the favourites",
                                            tint = if (starred) menuColours(section).strong else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
