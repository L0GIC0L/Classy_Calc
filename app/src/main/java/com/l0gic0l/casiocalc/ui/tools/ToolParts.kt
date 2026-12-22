package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.animate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.ui.components.appBarInsets
import kotlinx.coroutines.flow.first

/** True where there is height to spare for a large title: not on a phone held sideways. */
@Composable
internal fun roomForLargeTitle(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } >= 600.dp

/**
 * A screen with a back arrow and a large title that shrinks into the bar as the page scrolls, or while
 * [typing] needs the room; [actions] sit at the end of the bar. A [bottomBar] and a [floating] button
 * stay where they are while the page scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ToolScaffold(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    messages: SnackbarHostState? = null,
    typing: Boolean = false,
    bottomBar: @Composable () -> Unit = {},
    floating: @Composable () -> Unit = {},
    content: @Composable (Modifier) -> Unit,
) {
    val large = roomForLargeTitle()
    val behaviour = if (large) TopAppBarDefaults.exitUntilCollapsedScrollBehavior() else TopAppBarDefaults.pinnedScrollBehavior()
    val shrink = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(typing) {
        if (!typing || !large) return@LaunchedEffect
        val bar = behaviour.state
        // The bar knows how far it can shrink once it has been measured.
        val least = snapshotFlow { bar.heightOffsetLimit }.first { it > -Float.MAX_VALUE }
        animate(bar.heightOffset, least, animationSpec = shrink) { offset, _ -> bar.heightOffset = offset }
    }
    val back: @Composable () -> Unit = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") } }
    Scaffold(
        modifier = Modifier.nestedScroll(behaviour.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { if (messages != null) SnackbarHost(messages) },
        bottomBar = bottomBar,
        floatingActionButton = floating,
        topBar = {
            if (large) {
                MediumFlexibleTopAppBar(
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    subtitle = subtitle?.let { { Text(it) } },
                    navigationIcon = back,
                    actions = actions,
                    windowInsets = appBarInsets,
                    scrollBehavior = behaviour,
                )
            } else {
                TopAppBar(title = { Text(title, fontWeight = FontWeight.Bold) }, navigationIcon = back, actions = actions, windowInsets = appBarInsets, scrollBehavior = behaviour)
            }
        },
    ) { padding -> content(Modifier.padding(padding)) }
}

/** The scrolling column a tool's cards sit in; centred and width-limited on big screens. */
@Composable
internal fun ToolPage(modifier: Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) { content() }
    }
}
