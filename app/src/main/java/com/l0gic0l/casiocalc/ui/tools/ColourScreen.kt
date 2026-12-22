@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.math.tools.Rgb
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.roundToInt
import kotlin.random.Random

private val WHITE = Rgb(255, 255, 255)
private val BLACK = Rgb(0, 0, 0)
private val outlines = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Flower, MaterialShapes.Cookie6Sided,
    MaterialShapes.SoftBurst, MaterialShapes.Clover8Leaf, MaterialShapes.Gem, MaterialShapes.Puffy, MaterialShapes.Pentagon,
)

private val Rgb.compose get() = Color(argb)

/** Black or white, whichever can be read on this colour. */
private val Rgb.ink get() = if (contrast(WHITE) > contrast(BLACK)) WHITE else BLACK

/** A colour in every notation, its contrast, and the colours that go with it. */
@Composable
fun ColourScreen(vm: CalcViewModel, onBack: () -> Unit) {
    val form = rememberToolForm(vm, "colours", "colour" to "#3D7BD9", "other" to "#FFFFFF")
    ToolScreen("Colours", onBack, form) {
        val typed = Rgb.parse(form["colour"])
        val colour = typed ?: Rgb.parse("#3D7BD9")!!
        fun use(c: Rgb) { form["colour"] = c.hex }
        Swatch(colour) { use(Rgb(Random.nextInt(256), Random.nextInt(256), Random.nextInt(256))) }
        ToolEntries(form, Entry("colour", "Colour", "e.g. #3D7BD9 or 61, 123, 217", keyboard = KeyboardType.Text, error = "Three or six hex digits, or three numbers up to 255".takeIf { form["colour"].isNotBlank() && typed == null }))
        val mix = form.index("mix", 2)
        ChoiceCard("Mix it from", listOf("Hue, saturation, light", "Red, green, blue"), mix) { form["mix"] = "$it" }
        if (mix == 0) HslSliders(colour, ::use) else RgbSliders(colour, ::use)
        AnswerLines(notations(colour), code = true)

        SectionTitle("Text on it")
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((name, ink) in listOf("White" to WHITE, "Black" to BLACK)) Contrast("$name text", colour, ink, Modifier.weight(1f))
        }
        val other = Rgb.parse(form["other"])
        ToolEntries(form, Entry("other", "Compare it with", "e.g. #FFFFFF", keyboard = KeyboardType.Text, error = "Not a colour".takeIf { form["other"].isNotBlank() && other == null }))
        if (other != null) Contrast("Contrast of the two", other, colour, Modifier.fillMaxWidth())

        SectionTitle("Goes with")
        Swatches(listOf("Opposite" to 180.0, "Beside" to -30.0, "Beside" to 30.0, "Triad" to 120.0, "Triad" to 240.0).map { (n, turn) -> n to colour.turned(turn) }, ::use)
        SectionTitle("Darker and lighter")
        val (h, s, _) = colour.hsl
        Swatches(listOf(0.15, 0.3, 0.45, 0.6, 0.75, 0.9).map { "${(it * 100).roundToInt()} %" to Rgb.ofHsl(h, s, it) }, ::use)
    }
}

private fun notations(c: Rgb): List<Line> {
    fun degrees(x: Double) = "${x.roundToInt() % 360}°"
    fun percent(x: Double) = "${(x * 100).roundToInt()} %"
    val (h, s, l) = c.hsl
    val (hv, sv, v) = c.hsv
    return listOf(
        Line("Hex", c.hex), Line("RGB", "${c.r}, ${c.g}, ${c.b}"), Line("HSL", "${degrees(h)}, ${percent(s)}, ${percent(l)}"), Line("HSV", "${degrees(hv)}, ${percent(sv)}, ${percent(v)}"),
        Line("CMYK", c.cmyk.joinToString(", ") { percent(it) }), Line("RGB565", "0x%04X".format(c.rgb565), "Small displays"), Line("ARGB", "0xFF" + c.hex.drop(1), "Android"),
    )
}

/** The colour itself, on a shape that changes with every tap. */
@Composable
private fun Swatch(colour: Rgb, onTap: () -> Unit) {
    var outline by rememberSaveable { mutableIntStateOf(0) }
    val fill by animateColorAsState(colour.compose, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "swatch")
    val shape = rememberMorphingShape(outlines[outline % outlines.size])
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(196.dp).clip(shape).background(fill).clickable(onClickLabel = "Random colour") {
                outline++
                onTap()
            }.semantics { contentDescription = "Colour ${colour.hex}" },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(colour.hex, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold), color = colour.ink.compose)
                Text("Tap for another", style = MaterialTheme.typography.labelMedium, color = colour.ink.compose)
            }
        }
    }
}

@Composable
private fun HslSliders(colour: Rgb, onColour: (Rgb) -> Unit) {
    // Grey has no hue, so the sliders remember where they were as long as they still give this colour.
    var held by remember { mutableStateOf(colour.hsl) }
    val (h, s, l) = held.takeIf { Rgb.ofHsl(it.first, it.second, it.third) == colour } ?: colour.hsl
    fun set(next: Triple<Double, Double, Double>) {
        held = next
        onColour(Rgb.ofHsl(next.first, next.second, next.third))
    }
    SliderCard(
        Bar("Hue", h, 0.0, 359.0, "${h.roundToInt()}°", List(13) { Rgb.ofHsl(it * 30.0, s.coerceAtLeast(0.35), l.coerceIn(0.3, 0.7)).compose }) { set(Triple(it, s, l)) },
        Bar("Saturation", s, 0.0, 1.0, "${(s * 100).roundToInt()} %", listOf(Rgb.ofHsl(h, 0.0, l).compose, Rgb.ofHsl(h, 1.0, l).compose)) { set(Triple(h, it, l)) },
        Bar("Light", l, 0.0, 1.0, "${(l * 100).roundToInt()} %", listOf(Color.Black, Rgb.ofHsl(h, s, 0.5).compose, Color.White)) { set(Triple(h, s, it)) },
    )
}

@Composable
private fun RgbSliders(c: Rgb, onColour: (Rgb) -> Unit) = SliderCard(
    Bar("Red", c.r.toDouble(), 0.0, 255.0, "${c.r}", listOf(c.copy(r = 0).compose, c.copy(r = 255).compose)) { onColour(c.copy(r = it.roundToInt())) },
    Bar("Green", c.g.toDouble(), 0.0, 255.0, "${c.g}", listOf(c.copy(g = 0).compose, c.copy(g = 255).compose)) { onColour(c.copy(g = it.roundToInt())) },
    Bar("Blue", c.b.toDouble(), 0.0, 255.0, "${c.b}", listOf(c.copy(b = 0).compose, c.copy(b = 255).compose)) { onColour(c.copy(b = it.roundToInt())) },
)

/** A slider whose track shows the colours along it. */
private class Bar(val name: String, val value: Double, val from: Double, val to: Double, val shown: String, val track: List<Color>, val onChange: (Double) -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderCard(vararg bars: Bar) {
    Surface(shape = corner(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            for (b in bars) key(b.name) {
                Row {
                    Text(b.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text(b.shown, style = MaterialTheme.typography.labelLarge)
                }
                val interaction = remember { MutableInteractionSource() }
                val state = remember { SliderState(b.value.toFloat(), 0, b.from.toFloat()..b.to.toFloat()) }
                state.value = b.value.toFloat()
                Slider(
                    state = state, onValueChange = { b.onChange(it.toDouble()) }, interactionSource = interaction,
                    track = { Box(Modifier.fillMaxWidth().height(18.dp).clip(corner(9.dp)).background(Brush.horizontalGradient(b.track))) },
                    thumb = { SliderDefaults.Thumb(interaction, thumbSize = DpSize(6.dp, 36.dp)) },
                    modifier = Modifier.semantics { contentDescription = b.name },
                )
            }
        }
    }
}

/** How well [ink] reads on [ground], with the grade of WCAG 2.2. */
@Composable
private fun Contrast(title: String, ground: Rgb, ink: Rgb, modifier: Modifier) {
    val ratio = ground.contrast(ink)
    val fill by animateColorAsState(ground.compose, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "ground")
    // The words themselves must be readable even where the pair is not.
    val words = if (ratio >= 3) ink else ground.ink
    Surface(shape = corner(24.dp), color = fill, contentColor = words.compose, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = modifier.fillMaxHeight()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text("${Quantity.figures(ratio, 3)} : 1", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                when {
                    ratio >= 7 -> "AAA: good for any text"
                    ratio >= 4.5 -> "AA: good for any text"
                    ratio >= 3 -> "AA for large text only"
                    else -> "Too little for text"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Swatches(colours: List<Pair<String, Rgb>>, onPick: (Rgb) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        for ((name, c) in colours) {
            Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val fill by animateColorAsState(c.compose, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "swatch")
                Box(Modifier.size(48.dp).clip(corner(18.dp)).background(fill).clickable(onClickLabel = "Use this colour") { onPick(c) }.semantics { contentDescription = "$name, ${c.hex}" })
                Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}
