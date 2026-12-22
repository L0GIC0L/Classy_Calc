package com.l0gic0l.casiocalc.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.l0gic0l.casiocalc.ui.theme.corner

/** The tools of a mode, on a bar of their own that floats along the bottom of the screen. */
@Composable
fun ToolBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Box(
        modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)).padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(shape = corner(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
            Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

/** A tool on a [ToolBar]: an icon over its name. Its corners tighten under the finger, and it is filled while [active]. */
@Composable
fun ToolButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, active: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val down by animateFloatAsState(if (pressed) 1f else 0f, spring, label = "tool")
    val container by animateColorAsState(if (active) scheme.primary else scheme.secondaryContainer, MaterialTheme.motionScheme.fastEffectsSpec(), label = "toolColour")
    val content = if (active) scheme.onPrimary else scheme.onSecondaryContainer
    Surface(onClick = onClick, shape = corner(lerp(26.dp, 12.dp, down).coerceAtLeast(0.dp)), color = container, contentColor = content, interactionSource = interaction, modifier = modifier.heightIn(min = 60.dp)) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp).graphicsLayer { translationY = -2.dp.toPx() * down; scaleX = 1f + 0.12f * down; scaleY = scaleX })
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** What a tool or a cell can do: the name of each thing and what it does. */
@Composable
fun ToolMenu(open: Boolean, onClose: () -> Unit, items: List<Pair<String, () -> Unit>>) {
    DropdownMenu(open, onClose, shape = corner(20.dp), containerColor = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.padding(horizontal = 4.dp)) {
        items.forEachIndexed { i, (label, run) ->
            DropdownMenuItem(onClick = { onClose(); run() }, text = { Text(label) }, shape = MenuDefaults.itemShape(i, items.size).shape)
        }
    }
}

/** App bar insets that also keep clear of display cutouts in landscape. */
val appBarInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)

/** What the phone draws along the bottom. A page scrolls on under the navigation bar and ends above it; a keypad stands above it. */
val bottomInsets: WindowInsets
    @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)

/** The height of the navigation bar, to add to the end of a list. */
val barRoom: Dp
    @Composable get() = bottomInsets.exclude(WindowInsets.ime).asPaddingValues().calculateBottomPadding()

/** Keeps a page clear of a Scaffold's bars and of Android's keyboard, but lets it run on under the navigation bar. */
@Composable
fun Modifier.pagePadding(scaffold: PaddingValues): Modifier {
    val direction = LocalLayoutDirection.current
    val room = PaddingValues(start = scaffold.calculateStartPadding(direction), top = scaffold.calculateTopPadding(), end = scaffold.calculateEndPadding(direction))
    return padding(room).consumeWindowInsets(room).imePadding()
}
