package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.tools.Element
import com.l0gic0l.casiocalc.math.tools.Elements
import com.l0gic0l.casiocalc.math.tools.Family
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.overMargin
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.motion.rememberSeconds
import com.l0gic0l.casiocalc.ui.theme.LocalCorners
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val hues = mapOf(
    Family.NONMETAL to 210f, Family.NOBLE_GAS to 275f, Family.ALKALI to 4f, Family.ALKALINE_EARTH to 28f, Family.METALLOID to 160f,
    Family.HALOGEN to 188f, Family.POST_TRANSITION to 118f, Family.TRANSITION to 46f, Family.LANTHANIDE to 312f, Family.ACTINIDE to 338f,
)

@Composable
private fun familyColour(f: Family): Color = MaterialTheme.colorScheme.surface.luminance().let { if (it < 0.5f) Color.hsl(hues.getValue(f), 0.42f, 0.31f) else Color.hsl(hues.getValue(f), 0.72f, 0.84f) }

private val views = listOf("Family", "State", "Electronegativity", "Density")

/** The periodic table: tap an element for its data, or colour the table by what the elements are like. */
@Composable
fun PeriodicScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "periodic", "element" to "Au", "kelvin" to "298")
    ToolScreen("Periodic table", onBack, form) {
        val selected = Elements[form["element"]] ?: Elements.all.first()
        AtomCard(selected)
        val find = form["find"]
        ToolEntries(
            form,
            Entry("find", "Find", "Name, symbol or number", keyboard = KeyboardType.Text, error = "No element like that".takeIf { find.isNotBlank() && match(find) == null }),
        )
        LaunchedEffect(find) { match(find)?.let { form["element"] = it.symbol } }
        val view = form.index("view", views.size)
        ChoiceCard("Colour it by", views, view, perRow = 2) { form["view"] = "$it" }
        val kelvin = form.number("kelvin") ?: 298.0
        var family by rememberSaveable { mutableStateOf<Family?>(null) }
        Legend(view, kelvin, family, { family = if (family == it) null else it }, { form["kelvin"] = "$it" })
        val colours = tableColours(view, kelvin)
        Table(selected, view == 0, colours, { view == 0 && family != null && it.family != family }) {
            form["find"] = ""
            form["element"] = it.symbol
        }
        Facts(selected)
        ToolNote("Atomic weights from IUPAC; melting and boiling points mostly from the CRC Handbook, at 1 atm.")
    }
}

/** The element meant by a symbol, a number or the start of a name. */
private fun match(text: String): Element? {
    val t = text.trim()
    if (t.isEmpty()) return null
    return Elements.all.firstOrNull { it.symbol.equals(t, ignoreCase = true) || it.number.toString() == t }
        ?: Elements.all.firstOrNull { it.name.startsWith(t, ignoreCase = true) }
}

private val stateNames = listOf("Solid", "Liquid", "Gas", "Unknown")

@Composable
private fun stateColours(): List<Color> = MaterialTheme.colorScheme.run { listOf(surfaceContainerHighest, primary, tertiaryContainer, surfaceContainer) }

@Composable
private fun tableColours(view: Int, kelvin: Double): (Element) -> Color {
    val scheme = MaterialTheme.colorScheme
    val families = Family.entries.associateWith { familyColour(it) }
    val states = stateColours()
    fun shade(x: Double?) = if (x == null) scheme.surfaceContainer else lerp(scheme.surfaceContainerHighest, scheme.primary, x.toFloat().coerceIn(0f, 1f))
    return when (view) {
        0 -> { e -> families.getValue(e.family) }
        1 -> { e -> states[stateNames.indexOf(e.stateAt(kelvin) ?: "Unknown")] }
        2 -> { e -> shade(e.electronegativity?.let { (it - 0.7) / (3.98 - 0.7) }) }
        else -> { e -> shade(e.density?.let { it / 22.6 }) }
    }
}

@Composable
private fun Legend(view: Int, kelvin: Double, family: Family?, onFamily: (Family) -> Unit, onKelvin: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(24.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (view == 1) {
                Text("At ${temperature(kelvin)}", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = kelvin.toFloat(), onValueChange = { onKelvin(it.roundToInt()) }, valueRange = 0f..6000f,
                    modifier = Modifier.semantics { contentDescription = "Temperature" },
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (view) {
                    0 -> for (f in Family.entries) Chip(f.label, familyColour(f), family == f) { onFamily(f) }
                    1 -> stateNames.zip(stateColours()).forEach { (name, c) -> Chip(name, c) }
                    else -> {
                        Chip("Low", scheme.surfaceContainerHighest)
                        Chip(if (view == 2) "High: attracts electrons" else "High: up to 22.6 g/cm³", scheme.primary)
                        Chip("Unknown", scheme.surfaceContainer)
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, colour: Color, chosen: Boolean = false, onTap: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val round by animateDpAsState(if (chosen) 16.dp else 8.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chip")
    val shape = RoundedCornerShape(round.coerceAtLeast(0.dp))
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = if (colour == scheme.primary) scheme.onPrimary else scheme.onSurface,
        modifier = Modifier.clip(shape).background(colour).border(if (chosen) 2.dp else 1.dp, if (chosen) scheme.primary else scheme.outlineVariant, shape)
            .then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier).padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

/** All 118 in their places. On a phone the table is wider than the screen and scrolls sideways, following the choice. */
@Composable
private fun Table(selected: Element, filled: Boolean, colour: (Element) -> Color, faded: (Element) -> Boolean, onSelect: (Element) -> Unit) {
    BoxWithConstraints(Modifier.overMargin().fillMaxWidth()) {
        val cell = maxOf(48.dp, (maxWidth - 32.dp) / 18)
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
        LaunchedEffect(selected, cell) {
            val centre = with(density) { (16.dp + cell * (selected.column + 0.5f) - maxWidth / 2).roundToPx() }
            if (scroll.value == 0) scroll.scrollTo(centre) else scroll.animateScrollTo(centre, spring)
        }
        Box(Modifier.horizontalScroll(scroll).padding(horizontal = 16.dp)) {
            Box(Modifier.size(cell * 18, cell * 9.4f)) {
                for (e in Elements.all) {
                    val y = cell * e.row + if (e.row >= 7) cell * 0.4f else 0.dp
                    Cell(e, colour(e), faded(e), e === selected, filled, cell, Modifier.offset(cell * e.column, y)) { onSelect(e) }
                }
            }
        }
    }
}

@Composable
private fun Cell(e: Element, colour: Color, faded: Boolean, selected: Boolean, filled: Boolean, size: Dp, modifier: Modifier, onTap: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val spring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    // Where the colours stand for a value, the chosen element keeps its own and gets an outline instead.
    val fill by animateColorAsState(if (selected && filled) scheme.primary else colour, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "cell")
    val shown by animateFloatAsState(if (faded && !selected) 0.22f else 1f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "shown")
    val chosen by animateFloatAsState(if (selected) 1f else 0f, spring, label = "chosen")
    val corner = LocalCorners.current
    val ink = if (fill.luminance() > 0.4f) Color(0xFF14161B) else Color(0xFFF4F5F8)
    Column(
        modifier.size(size).padding(1.5.dp).graphicsLayer {
            scaleX = 1f + 0.12f * chosen
            scaleY = scaleX
            alpha = shown
            shape = RoundedCornerShape(((9 + 14 * chosen).coerceAtLeast(0f) * corner).dp)
            clip = true
        }.background(fill).then(if (selected && !filled) Modifier.border(3.dp, scheme.onSurface, RoundedCornerShape((23 * corner).dp)) else Modifier)
            .clickable(onClick = onTap).clearAndSetSemantics { contentDescription = "${e.name}, ${e.number}" },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text("${e.number}", fontSize = 9.sp, lineHeight = 10.sp, color = ink.copy(alpha = 0.8f))
        Text(e.symbol, fontSize = 16.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = ink)
    }
}

/** The chosen element with its shells of electrons going round. */
@Composable
private fun AtomCard(e: Element) {
    val scheme = MaterialTheme.colorScheme
    val seconds = rememberSeconds(decorativeMotion())
    val container by animateColorAsState(familyColour(e.family), MaterialTheme.motionScheme.defaultEffectsSpec(), label = "family")
    val shells = remember(e) { e.shells }
    val rings by animateFloatAsState(shells.size.toFloat(), MaterialTheme.motionScheme.slowSpatialSpec(), label = "rings")
    Surface(shape = corner(32.dp), color = container, contentColor = scheme.onSurface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(148.dp).clearAndSetSemantics {}) {
                    val outer = size.minDimension / 2 - 4.dp.toPx()
                    val inner = 27.dp.toPx()
                    drawCircle(scheme.primary, inner - 4.dp.toPx())
                    shells.forEachIndexed { i, electrons ->
                        val r = inner + (outer - inner) * (i + 1) / rings.coerceAtLeast(1f)
                        if (r > outer * 1.3f) return@forEachIndexed
                        drawCircle(scheme.onSurface.copy(alpha = 0.25f), r, style = Stroke(1.dp.toPx()))
                        // Inner shells go round faster, and every other one the other way.
                        val turn = seconds.floatValue * (if (i % 2 == 0) 0.9f else -0.9f) / (i + 1)
                        repeat(electrons) { k ->
                            val a = turn + 2 * PI.toFloat() * k / electrons
                            drawCircle(scheme.onSurface, 2.6.dp.toPx(), Offset(center.x + r * cos(a), center.y + r * sin(a)))
                        }
                    }
                }
                Text(e.symbol, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onPrimary)
            }
            Column(Modifier.padding(start = 16.dp)) {
                Text("${e.number}", style = MaterialTheme.typography.titleMedium)
                Text(e.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(e.family.label, style = MaterialTheme.typography.bodyMedium)
                Text("${mass(e)} g/mol", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** The weight as tabulated; in brackets the mass number of the longest-lived isotope. */
private fun mass(e: Element) = if (e.longestLived) "[${e.mass.toInt()}]" else Quantity.figures(e.mass, 9)

private fun temperature(k: Double) = "${Quantity.figures(k - 273.15, 5)} °C, ${Quantity.figures((k - 273.15) * 1.8 + 32, 5)} °F"

@Composable
private fun Facts(e: Element) {
    val room = e.stateAt(298.15)
    AnswerTiles(listOfNotNull(room?.let { "At 25 °C" to it }, e.electronegativity?.let { "Electronegativity" to Quantity.figures(it) }))
    AnswerLines(
        listOfNotNull(
            Line("Electrons", e.printed), Line("In each shell", e.shells.joinToString(", ")),
            e.melts?.let { Line("Melts at", temperature(it)) }, e.boils?.let { Line(if (e.sublimes) "Sublimes at" else "Boils at", temperature(it)) },
            e.density?.let { Line("Density", if (it < 0.02) "${Quantity.figures(it * 1000, 4)} g/L" else "${Quantity.figures(it, 4)} g/cm³") },
            Line("Place", if (e.group > 0) "Group ${e.group}, period ${e.period}" else "Period ${e.period}, below the table"),
        ),
    )
}
