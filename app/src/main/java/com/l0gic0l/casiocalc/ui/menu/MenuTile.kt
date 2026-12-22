package com.l0gic0l.casiocalc.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.MenuLayout
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.motion.pressScale
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlinx.coroutines.delay

/** One sub-app on the menu, in the layout chosen in Settings. A long press opens [TileOptions]. */
@Composable
internal fun MenuTile(
    app: SubApp,
    number: String,
    index: Int,
    prefs: UiPrefs,
    animate: Boolean,
    short: Boolean,
    onPrefs: ((UiPrefs) -> UiPrefs) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colours = menuColours(app.section, index)
    // Entrance: each tile springs up a moment after the one before it, its badge turning into place.
    val appear = remember { Animatable(if (animate) 0f else 1f) }
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (appear.value < 1f) {
            delay(30L * index.coerceAtMost(20))
            appear.animateTo(1f, spring)
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    var options by remember { mutableStateOf(false) }
    val layout = prefs.menuLayout
    val shape = corner(if (layout == MenuLayout.TILES) 28.dp else 20.dp)
    // A hint of the section's colour, still see-through enough for the background to move behind it.
    val container = lerp(scheme.surfaceContainerLow, colours.container, 0.42f).copy(alpha = 0.92f)
    Box(modifier.pressScale(interaction).graphicsLayer {
        val p = appear.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 40.dp.toPx()
        scaleX = 0.8f + 0.2f * p
        scaleY = scaleX
    }) {
        CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(container)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.Button,
                        onLongClickLabel = "Options",
                        onLongClick = { options = true },
                        onClick = onClick,
                    ),
            ) {
                val badge: @Composable (Int) -> Unit = { size ->
                    ShapeBadge(
                        app.icon, badgeOf(app), colours.strong, colours.onStrong,
                        Modifier.graphicsLayer { rotationZ = (1f - appear.value) * -120f },
                        size = size.dp, active = pressed || options,
                    )
                }
                when (layout) {
                    MenuLayout.TILES -> Tile(app.title, number, if (short) 104 else 128, short) { badge(if (short) 48 else 58) }
                    MenuLayout.COMPACT -> CompactTile(app.title) { badge(44) }
                    MenuLayout.LIST -> ListTile(app, number) { badge(48) }
                }
            }
            TileOptions(options, app, prefs, onPrefs) { options = false }
        }
    }
}

@Composable
private fun Tile(title: String, number: String, height: Int, short: Boolean, badge: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().height(height.dp)) {
        if (number.isNotEmpty()) {
            // The number is only the calculator's look, so TalkBack does not read it with every tile.
            Text(
                number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 9.dp).clearAndSetSemantics {},
            )
        }
        Column(Modifier.align(Alignment.Center).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            badge()
            TileTitle(title, 14, 1, Modifier.padding(top = if (short) 6.dp else 9.dp))
        }
    }
}

@Composable
private fun CompactTile(title: String, badge: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        badge()
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TileTitle(title, 11, 2) }
    }
}

/** A tile's name, made smaller rather than cut short. */
@Composable
private fun TileTitle(title: String, size: Int, lines: Int, modifier: Modifier = Modifier) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge.copy(lineHeight = 1.15f.sp * size),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = lines,
        softWrap = lines > 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = size.sp, stepSize = 0.5.sp),
        modifier = modifier,
    )
}

@Composable
private fun ListTile(app: SubApp, number: String, badge: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        badge()
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(app.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                app.hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (number.isNotEmpty()) {
            Text(number, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.outline, modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

/** What a long press on a tile offers: pin it, open the app on it, or take it off the menu. */
@Composable
private fun TileOptions(expanded: Boolean, app: SubApp, prefs: UiPrefs, onPrefs: ((UiPrefs) -> UiPrefs) -> Unit, onDismiss: () -> Unit) {
    fun choose(change: (UiPrefs) -> UiPrefs) {
        onDismiss()
        onPrefs(change)
    }
    DropdownMenu(expanded, onDismiss, shape = corner(20.dp)) {
        val pinned = app.id in prefs.favourites
        DropdownMenuItem(
            text = { Text(if (pinned) "Remove from favourites" else "Add to favourites") },
            leadingIcon = { Icon(if (pinned) Icons.Default.StarBorder else Icons.Default.Star, contentDescription = null) },
            onClick = { choose { it.copy(favourites = if (pinned) it.favourites - app.id else it.favourites + app.id) } },
        )
        // Settings can neither be hidden nor be the first screen.
        if (app.id != "settings") {
            val first = prefs.startId == app.id
            DropdownMenuItem(
                text = { Text(if (first) "Start on the main menu" else "Start the app here") },
                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                onClick = { choose { it.startingOn(if (first) "" else app.id) } },
            )
            DropdownMenuItem(
                text = { Text("Hide from the menu") },
                leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                onClick = { choose { it.copy(hiddenApps = it.hiddenApps + app.id) } },
            )
        }
    }
}
