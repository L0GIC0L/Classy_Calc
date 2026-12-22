@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.IconShape
import com.l0gic0l.casiocalc.data.LookPreset
import com.l0gic0l.casiocalc.data.MenuBackground
import com.l0gic0l.casiocalc.data.MenuLayout
import com.l0gic0l.casiocalc.data.ScreenTransition
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.Calculator
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.Template
import com.l0gic0l.casiocalc.math.editor.TemplateKind
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.parse.Parser
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.effects.Confetti
import com.l0gic0l.casiocalc.ui.effects.MenuBackdrop
import com.l0gic0l.casiocalc.ui.effects.ParticleField
import com.l0gic0l.casiocalc.ui.effects.rememberParticleState
import com.l0gic0l.casiocalc.ui.expressive.Badge
import com.l0gic0l.casiocalc.ui.expressive.ShapeBadge
import com.l0gic0l.casiocalc.ui.graph.GridColors
import com.l0gic0l.casiocalc.ui.graph.Plot
import com.l0gic0l.casiocalc.ui.graph.Viewport
import com.l0gic0l.casiocalc.ui.graph.drawGridAndAxes
import com.l0gic0l.casiocalc.ui.graph.drawPlot
import com.l0gic0l.casiocalc.ui.graph.graphPalette
import com.l0gic0l.casiocalc.ui.graph.rememberDrawIn
import com.l0gic0l.casiocalc.ui.keypad.InputState
import com.l0gic0l.casiocalc.ui.keypad.Keypad
import com.l0gic0l.casiocalc.ui.keypad.Keys
import com.l0gic0l.casiocalc.ui.math.MathView
import com.l0gic0l.casiocalc.ui.math.defaultMathColors
import com.l0gic0l.casiocalc.ui.menu.LivingMark
import com.l0gic0l.casiocalc.ui.menu.MenuColours
import com.l0gic0l.casiocalc.ui.menu.Section
import com.l0gic0l.casiocalc.ui.menu.SubApp
import com.l0gic0l.casiocalc.ui.menu.badgeOf
import com.l0gic0l.casiocalc.ui.menu.menuColours
import com.l0gic0l.casiocalc.ui.menu.subApps
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.reveal
import com.l0gic0l.casiocalc.ui.theme.LocalPrefs
import com.l0gic0l.casiocalc.ui.theme.corner
import com.l0gic0l.casiocalc.ui.theme.schemeOf
import kotlinx.coroutines.delay
import kotlin.math.sin

/*
 * The card on top of a Settings page: a small working model of what the page changes. TalkBack skips
 * those that only show how something looks.
 */

@Composable
private fun PreviewCard(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.surfaceContainerHigh, content: @Composable () -> Unit) {
    Surface(shape = corner(28.dp), color = color, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier.fillMaxWidth()) { content() }
}

private fun digits(text: String): List<Node> = text.map { TokenNode(Tokens.digit(it - '0')) }

/** Between them these show every setting on the page: angle, fractions, digits and complex numbers. */
private val samples: List<MathRow> = listOf(
    MathRow(listOf<Node>(TokenNode(Tokens.fn("sin"))) + digits("30") + TokenNode(Tokens.RPAREN)),
    MathRow(listOf(Template.create(TemplateKind.FRACTION, digits("7"), digits("4")))),
    MathRow(listOf(TokenNode(Tokens.E), Template.create(TemplateKind.POWER, digits("12")))),
    MathRow(listOf(Template.create(TemplateKind.SQRT, listOf<Node>(TokenNode(Tokens.NEG)) + digits("4")))),
)

/** Four calculations, answered with the current settings. */
@Composable
internal fun CalcPreview(vm: CalcViewModel) {
    val settings = vm.settings
    val muted = defaultMathColors().copy(normal = MaterialTheme.colorScheme.onSurfaceVariant, operator = MaterialTheme.colorScheme.onSurfaceVariant)
    PreviewCard {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (pair in samples.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (row in pair) {
                        val answer = remember(row, settings) {
                            runCatching {
                                val expr = Parser.parse(row)
                                Formatter(settings).format(Calculator.evaluator(expr, Memory(), settings).eval(expr))
                            }
                        }
                        Surface(shape = corner(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.weight(1f)) {
                            Column(Modifier.height(78.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                MathView(row, fontSize = 14.sp, colors = muted)
                                val result = answer.getOrNull()
                                Box(
                                    Modifier.align(Alignment.End).horizontalScroll(rememberScrollState())
                                        .reveal(vm.prefs.answerMotion, replay = result?.let(RowText::linear) ?: "error"),
                                ) {
                                    if (result != null) {
                                        MathView(result, fontSize = 20.sp)
                                    } else {
                                        Text(CalcViewModel.errorMessage(answer.exceptionOrNull()!!), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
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

/** ∫₀³ x² dx = 9, which shows the maths font at its best. */
private val showpiece = MathRow(
    listOf(
        Template.create(TemplateKind.INTEGRAL, digits("0"), digits("3"), listOf(TokenNode(Tokens.X), Template.create(TemplateKind.POWER, digits("2")))),
        TokenNode(Tokens.EQ),
    ) + digits("9"),
)

/** A line of maths over four small tiles: corners, icon shapes, colours and type at a glance. */
@Composable
internal fun LookPreview() {
    val prefs = LocalPrefs.current
    PreviewCard(Modifier.clearAndSetSemantics {}) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.fillMaxWidth().height(84.dp).clip(corner(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentAlignment = Alignment.Center,
            ) { MathView(showpiece, fontSize = (26 * prefs.displaySize.factor).sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((i, section) in listOf(Section.CALCULATOR, Section.ELECTRONICS, Section.SCIENCE, Section.EVERYDAY).withIndex()) {
                    val app = remember { subApps.filter { it.section == section }[i] }
                    MiniTile(menuColours(section, i), Modifier.weight(1f), 16.dp) {
                        ShapeBadge(app.icon, badgeOf(app), it.strong, it.onStrong, size = 40.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTile(colours: MenuColours, modifier: Modifier, round: Dp, content: @Composable (MenuColours) -> Unit) {
    Box(modifier.clip(corner(round)).background(colours.container).padding(vertical = 10.dp), contentAlignment = Alignment.Center) { content(colours) }
}

/** The looks that change several settings at once, each as a small picture of itself. */
@Composable
internal fun LookPresetRow(prefs: UiPrefs, onPick: (LookPreset) -> Unit) {
    val systemDark = isSystemInDarkTheme()
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (preset in LookPreset.entries) {
            val look = remember(preset, prefs) { preset.applyTo(prefs) }
            val scheme = remember(preset, systemDark) { schemeOf(preset.applyTo(UiPrefs()), systemDark) }
            PresetCard(preset, look, scheme, chosen = look == prefs) { onPick(preset) }
        }
    }
}

@Composable
private fun PresetCard(preset: LookPreset, look: UiPrefs, scheme: ColorScheme, chosen: Boolean, onClick: () -> Unit) {
    val corners = look.corners.factor
    val border by animateColorAsState(if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "preset")
    val shapes = when (look.iconShape) {
        IconShape.MIXED -> listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny)
        IconShape.COOKIE -> List(3) { MaterialShapes.Cookie9Sided }
        IconShape.CIRCLE -> List(3) { MaterialShapes.Circle }
        IconShape.SQUARE -> List(3) { MaterialShapes.Square }
    }
    Column(
        Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(20.dp * corners))
            .background(scheme.background)
            .border(if (chosen) 3.dp else 1.dp, border, RoundedCornerShape(20.dp * corners))
            .selectable(chosen, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            shapes.zip(listOf(scheme.primary, scheme.tertiary, scheme.secondary)).forEach { (shape, colour) -> Box(Modifier.size(22.dp).background(colour, shape.toShape())) }
        }
        Box(Modifier.fillMaxWidth().height(16.dp).background(scheme.primaryContainer, RoundedCornerShape(8.dp * corners)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.padding(end = 4.dp).size(16.dp))
            Text(preset.label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1)
        }
    }
}

/** Plays the screen change, a spring and an answer. It plays again after every change, and on a tap. */
@Composable
internal fun MotionPreview(prefs: UiPrefs) {
    var round by remember { mutableIntStateOf(0) }
    val moving = listOf(prefs.motion, prefs.motionSpeed, prefs.transition, prefs.answerMotion, prefs.reduceMotion, prefs.answerSparkles, prefs.celebrate)
    LaunchedEffect(moving) { round++ }
    PreviewCard {
        Box(Modifier.clickable(onClickLabel = "Play again") { round++ }) {
            Row(Modifier.height(190.dp).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ScreenModel(prefs.transition, round)
                Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    SpringModel(round)
                    AnswerModel(prefs, round)
                }
            }
            IconButton(onClick = { round++ }, modifier = Modifier.align(Alignment.TopEnd)) { Icon(Icons.Default.Replay, contentDescription = "Play again") }
        }
    }
}

/** A small phone on which a screen opens over the menu. */
@Composable
private fun ScreenModel(kind: ScreenTransition, round: Int) {
    val scheme = MaterialTheme.colorScheme
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val open = remember { Animatable(1f) }
    LaunchedEffect(round) {
        open.snapTo(0f)
        delay(350)
        open.animateTo(1f, spec)
    }
    Box(Modifier.width(86.dp).fillMaxSize().clearAndSetSemantics {}.clip(corner(16.dp)).background(scheme.surfaceContainerLowest)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0..1) Box(Modifier.weight(1f).height(28.dp).background(if (row == 1 && i == 0) scheme.primary else scheme.primaryContainer, corner(8.dp)))
            }
        }
        Column(
            Modifier.fillMaxSize().graphicsLayer {
                val p = open.value
                when (kind) {
                    ScreenTransition.GROW -> {
                        scaleX = 0.2f + 0.8f * p
                        scaleY = scaleX
                        alpha = (p * 3f).coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0.28f, 0.34f)
                    }
                    ScreenTransition.SLIDE -> translationX = (1f - p) * size.width
                    ScreenTransition.RISE -> translationY = (1f - p) * size.height
                    ScreenTransition.FADE -> alpha = p.coerceIn(0f, 1f)
                }
            }.background(scheme.primary, corner(16.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.width(36.dp).height(8.dp).background(scheme.onPrimary, corner(4.dp)))
            for (i in 0..2) Box(Modifier.fillMaxWidth().height(20.dp).background(scheme.onPrimary.copy(alpha = 0.25f), corner(6.dp)))
        }
    }
}

/** A badge that jumps from one end of a track to the other. */
@Composable
private fun SpringModel(round: Int) {
    val scheme = MaterialTheme.colorScheme
    val at by animateFloatAsState(if (round % 2 == 0) 0f else 1f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "spring")
    BoxWithConstraints(Modifier.padding(end = 40.dp).fillMaxWidth().height(48.dp).clearAndSetSemantics {}, contentAlignment = Alignment.CenterStart) {
        val run = maxWidth - 44.dp
        Box(Modifier.fillMaxWidth().height(6.dp).background(scheme.primaryContainer, corner(3.dp)))
        ShapeBadge(Icons.Default.AutoAwesome, Badge.COOKIE, scheme.primary, scheme.onPrimary, Modifier.graphicsLayer { translationX = run.toPx() * at; rotationZ = at * 180f }, size = 44.dp)
    }
}

/** 6 × 7 and its answer, with whatever goes with it. */
@Composable
private fun AnswerModel(prefs: UiPrefs, round: Int) {
    val scheme = MaterialTheme.colorScheme
    val particles = rememberParticleState(seed = 5)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current.density
    LaunchedEffect(round) { if (prefs.showResultParticles && size.width > 0) particles.burst(size.width * 0.82f, size.height * 0.6f, 20, density) }
    Box(
        Modifier.fillMaxWidth().height(92.dp).clearAndSetSemantics {}.clip(corner(20.dp)).background(scheme.surfaceContainerLowest).onSizeChanged { size = it },
    ) {
        Text("6 × 7", style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant, modifier = Modifier.align(Alignment.TopStart).padding(12.dp))
        Text(
            "42",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 16.dp, vertical = 6.dp).reveal(prefs.answerMotion, replay = round),
        )
        ParticleField(particles, listOf(scheme.primary, scheme.tertiary, scheme.secondary), Modifier.fillMaxSize(), count = 0, running = prefs.showResultParticles)
        if (prefs.celebrate) Confetti(round, Modifier.fillMaxSize(), x = 0.8f, y = 0.9f)
    }
}

/** The menu's background with a few tiles in the chosen layout. */
@Composable
internal fun MenuPreview(prefs: UiPrefs) {
    val shown = remember(prefs.favourites) { prefs.favourites.mapNotNull { id -> subApps.firstOrNull { it.id == id } } + listOf("run", "ohm", "constants", "graph", "wires", "percent", "circuits", "physics", "rf").mapNotNull { id -> subApps.firstOrNull { it.id == id } } }.distinct()
    val particles = rememberParticleState()
    val moving = decorativeMotion()
    PreviewCard(Modifier.clearAndSetSemantics {}) {
        Box(Modifier.height(190.dp).clipToBounds().background(MaterialTheme.colorScheme.background)) {
            MenuBackdrop(prefs.menuBackground, particles, Modifier.fillMaxSize())
            when (prefs.menuLayout) {
                MenuLayout.TILES -> TileModel(shown.take(3), 3, 18.dp, big = true, prefs)
                MenuLayout.COMPACT -> TileModel(shown.take(8), 4, 14.dp, big = false, prefs)
                MenuLayout.LIST -> Column(Modifier.align(Alignment.Center).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for ((i, app) in shown.take(3).withIndex()) {
                        val c = menuColours(app.section, i)
                        Row(Modifier.fillMaxWidth().clip(corner(14.dp)).background(c.container.copy(alpha = 0.9f)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            ShapeBadge(app.icon, badgeOf(app), c.strong, c.onStrong, size = 34.dp)
                            Text(app.title, color = c.onContainer, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 12.dp).weight(1f))
                            if (prefs.menuNumbers) Text("${i + 1}", color = c.onContainer, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            if (!moving && prefs.menuBackground == MenuBackground.SPARKS) {
                Text("Sparks rest while motion is reduced", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp))
            }
        }
    }
}

@Composable
private fun TileModel(apps: List<SubApp>, columns: Int, round: Dp, big: Boolean, prefs: UiPrefs) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        for (row in apps.withIndex().chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((i, app) in row) {
                    val c = menuColours(app.section, i)
                    Box(Modifier.weight(1f).clip(corner(round)).background(c.container.copy(alpha = 0.9f)).padding(vertical = if (big) 16.dp else 8.dp, horizontal = 4.dp)) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            ShapeBadge(app.icon, badgeOf(app), c.strong, c.onStrong, size = if (big) 48.dp else 32.dp)
                            Text(app.title, color = c.onContainer, maxLines = 1, style = if (big) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = if (big) 10.dp else 4.dp))
                        }
                        if (prefs.menuNumbers) Text("${i + 1}", color = c.onContainer, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp))
                    }
                }
            }
        }
    }
}

/** Some of the keys, working, with what they type above them. */
@Composable
internal fun KeypadPreview(prefs: UiPrefs) {
    val input = remember { InputState() }
    // On the screen's own background, as on Run-Matrix, so the key colours are the real ones.
    PreviewCard(color = MaterialTheme.colorScheme.background) {
        Column {
            Box(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (input.revision >= 0 && input.isEmpty) {
                    Text("Try the keys", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Box(Modifier.horizontalScroll(rememberScrollState(), reverseScrolling = true)) { MathView(input.row, fontSize = 20.sp, revision = input.revision) }
                }
            }
            Keypad(
                state = input,
                // The sample line stays short, and keys that open something do nothing here.
                onAction = { a ->
                    if (input.row.nodes.size > 24) input.clear()
                    input.apply(a, Tokens.X)
                },
                modifier = Modifier.height(176.dp * prefs.keypadSize.factor).padding(bottom = 8.dp),
                haptics = prefs.haptics,
                showHints = prefs.keyHints,
                sound = prefs.keySound,
                hapticStrength = prefs.hapticStrength,
                functionRows = remember { listOf(listOf(Keys.functionRows[0][0], Keys.functionRows[0][2], Keys.functionRows[0][5]) + Keys.functionRows[1].slice(1..3)) },
                numberRows = remember { Keys.numberRows.take(2) },
            )
        }
    }
}

/** Two curves with the page's grid, axes, labels and line width. */
@Composable
internal fun GraphPreview(prefs: UiPrefs) {
    val scheme = MaterialTheme.colorScheme
    val palette = graphPalette()
    val plots = remember(palette) {
        listOf(
            Plot(0, GraphFunction(), { x -> 2.2 * sin(x) }, null, palette[0]),
            Plot(1, GraphFunction(), { x -> 0.18 * x * x - 2.4 }, null, palette[1]),
        )
    }
    val measurer = rememberTextMeasurer()
    val drawn = rememberDrawIn(prefs.graphDrawIn)
    PreviewCard(Modifier.clearAndSetSemantics {}) {
        Canvas(Modifier.height(190.dp).fillMaxWidth().clipToBounds().background(scheme.surfaceContainerLowest)) {
            val vp = Viewport(-7.0, 7.0, -3.2, 3.2, size.width, size.height)
            drawGridAndAxes(vp, 1.0, 1.0, prefs.graphGrid, prefs.graphAxes, prefs.graphLabels, GridColors(scheme.outlineVariant.copy(alpha = 0.5f), scheme.onSurfaceVariant, scheme.onSurfaceVariant), measurer)
            for (p in plots) drawPlot(vp, p, ViewWindow(), prefs.graphLine.dp.dp.toPx(), drawn.value) { _, x -> x to 0.0 }
        }
    }
}

/** The app's mark, for the About page. */
@Composable
internal fun AboutPreview() {
    var taps by remember { mutableIntStateOf(0) }
    PreviewCard {
        Box(Modifier.fillMaxWidth().heightIn(min = 170.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LivingMark(96.dp) { taps++ }
                Text("Classy Calc", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            }
            Confetti(taps.takeIf { it > 0 }, Modifier.fillMaxSize(), x = 0.5f, y = 0.7f)
        }
    }
}
