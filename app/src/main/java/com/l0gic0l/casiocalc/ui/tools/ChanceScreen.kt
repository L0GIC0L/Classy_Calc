@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.casiocalc.ui.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.casiocalc.math.tools.Chance
import com.l0gic0l.casiocalc.math.tools.Quantity
import com.l0gic0l.casiocalc.ui.CalcViewModel
import com.l0gic0l.casiocalc.ui.expressive.SectionTitle
import com.l0gic0l.casiocalc.ui.expressive.rememberMorphingShape
import com.l0gic0l.casiocalc.ui.motion.decorativeMotion
import com.l0gic0l.casiocalc.ui.theme.corner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val sides = listOf(4, 6, 8, 10, 12, 20, 100)
private val chance = Chance()

/** Dice, coins, random numbers and lots. */
@Composable
fun ChanceScreen(vm: CalcViewModel, onBack: () -> Unit, initialTab: Int = 0) {
    val form = rememberToolForm(vm, "dice", "sides" to "1", "dice" to "2", "from" to "1", "to" to "49", "count" to "6", "names" to "Tea, Coffee, Water")
    ToolScreen("Dice & random", onBack, form, listOf("Dice", "Coin", "Numbers", "Lots"), initialTab) { tab ->
        when (tab) {
            0 -> DiceTab(form)
            1 -> CoinTab()
            2 -> NumbersTab(form)
            else -> LotsTab(form)
        }
    }
}

/** The table things are thrown on. */
@Composable
private fun Stage(onTap: () -> Unit, label: String, content: @Composable () -> Unit) {
    Surface(shape = corner(32.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.clickable(onClickLabel = label, onClick = onTap).heightIn(min = 220.dp).padding(20.dp), contentAlignment = Alignment.Center) { content() }
    }
}

@Composable
private fun DiceTab(form: ToolForm) {
    val n = sides[form.index("sides", sides.size)]
    val count = (form["dice"].toIntOrNull() ?: 2).coerceIn(1, 10)
    var throws by rememberSaveable { mutableIntStateOf(0) }
    var faces by rememberSaveable { mutableStateOf(List(count) { n }) }
    var history by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    val tap = rememberTap()
    // Dice put on the table show their highest face until they are thrown.
    fun lay(dice: Int, of: Int) { faces = List(dice) { of }; throws = 0 }
    fun roll() {
        tap()
        faces = chance.dice(count, n)
        history = (listOf(faces.sum()) + history).take(12)
        throws++
    }
    Stage(::roll, "Roll") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
            val size = if (count <= 2) 104.dp else if (count <= 6) 80.dp else 60.dp
            faces.forEachIndexed { i, face -> Die(face, n, throws, i, size) }
        }
    }
    MainButton("Roll", Icons.Default.Casino, onClick = ::roll)
    if (throws > 0) {
        val sum = faces.sum()
        val odds = Chance.atLeast(count, n, sum)
        AnswerCard(if (count == 1) "You rolled" else "Together", "$sum", if (odds > 0.9999999) null else "The chance of this or more is ${Quantity.figures(odds * 100, 3)} %")
    }
    ChoiceCard("Sides", sides.map { "$it" }, sides.indexOf(n), perRow = 7) { form["sides"] = "$it"; lay(count, sides[it]) }
    StepperCard("Dice", count, 1..10, { form["dice"] = "$it"; lay(it, n) })
    if (history.size > 1) {
        SectionTitle("Before that")
        Balls(history.drop(1).map { "$it" }, small = true)
    }
}

/** A die that tumbles to rest on [face] each time [throwing] changes, showing other faces on the way. */
@Composable
private fun Die(face: Int, sides: Int, throwing: Int, index: Int, size: Dp) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    val fall = remember { Animatable(1f) }
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    var shown by remember(face, throwing) { mutableIntStateOf(face) }
    var spin by remember { mutableIntStateOf(0) }
    LaunchedEffect(throwing) {
        if (throwing == 0 || !moving) return@LaunchedEffect
        spin = Random.nextInt(-2, 3) * 180 + if (index % 2 == 0) 360 else -360
        fall.snapTo(0f)
        launch {
            repeat(5) {
                shown = Random.nextInt(sides) + 1
                delay(70)
            }
            shown = face
        }
        delay(30L * index)
        fall.animateTo(1f, spring)
    }
    val shape = rememberMorphingShape(
        when (sides) {
            4 -> MaterialShapes.Triangle
            6 -> MaterialShapes.Square
            8 -> MaterialShapes.Diamond
            10 -> MaterialShapes.Cookie4Sided
            12 -> MaterialShapes.Pentagon
            20 -> MaterialShapes.Gem
            else -> MaterialShapes.Circle
        },
        turn = 0f,
    )
    val colours = listOf(scheme.primary to scheme.onPrimary, scheme.tertiary to scheme.onTertiary, scheme.secondary to scheme.onSecondary)
    val (fill, ink) = colours[index % 3]
    Box(
        Modifier.size(size).graphicsLayer {
            val p = fall.value
            rotationZ = (1 - p) * spin
            translationY = -(1 - p) * 90.dp.toPx()
            val s = 0.6f + 0.4f * p
            scaleX = s
            scaleY = s
        }.background(fill, shape).semantics { contentDescription = "Die showing $shown" },
        contentAlignment = Alignment.Center,
    ) {
        if (sides == 6) Pips(shown, ink, size)
        else Text(
            "$shown", fontSize = (size.value * if (shown > 99) 0.26f else 0.36f).sp, fontWeight = FontWeight.Black, color = ink,
            // A triangle's middle is below that of its box.
            modifier = Modifier.offset(y = if (sides == 4) size * 0.1f else 0.dp).clearAndSetSemantics {},
        )
    }
}

private val pips = mapOf(1 to listOf(4), 2 to listOf(0, 8), 3 to listOf(0, 4, 8), 4 to listOf(0, 2, 6, 8), 5 to listOf(0, 2, 4, 6, 8), 6 to listOf(0, 2, 3, 5, 6, 8))

@Composable
private fun Pips(face: Int, ink: Color, size: Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        for (at in pips.getValue(face.coerceIn(1, 6))) {
            drawCircle(ink, this.size.width * 0.085f, center + androidx.compose.ui.geometry.Offset((at % 3 - 1) * this.size.width * 0.26f, (at / 3 - 1) * this.size.width * 0.26f))
        }
    }
}

@Composable
private fun CoinTab() {
    var tosses by rememberSaveable { mutableStateOf(emptyList<Boolean>()) }
    val angle = remember { Animatable(if (tosses.firstOrNull() == false) 180f else 0f) }
    val height = remember { Animatable(0f) }
    val moving = decorativeMotion()
    val tap = rememberTap()
    fun toss() {
        tap()
        tosses = listOf(Random.nextBoolean()) + tosses
    }
    LaunchedEffect(tosses.size) {
        val heads = tosses.firstOrNull() ?: return@LaunchedEffect
        val end = if (heads) 0f else 180f
        if (!moving) {
            angle.snapTo(end)
            return@LaunchedEffect
        }
        angle.snapTo(angle.value.mod(360f))
        launch { angle.animateTo(5 * 360f + end, tween(1100, easing = FastOutSlowInEasing)) }
        height.animateTo(1f, tween(1100, easing = androidx.compose.animation.core.LinearEasing))
        height.snapTo(0f)
    }
    Stage(::toss, "Toss") {
        val a = angle.value
        val heads = cos(a / 180f * PI.toFloat()) >= 0
        Box(
            Modifier.size(148.dp).graphicsLayer {
                rotationX = a
                cameraDistance = 14 * density
                translationY = -60.dp.toPx() * sin(height.value * PI.toFloat())
            }.background(Brush.linearGradient(listOf(Color(0xFFFFE28A), Color(0xFFD79A22))), CircleShape).padding(9.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFE9B23C), Color(0xFFFFD978))), CircleShape)
                .semantics { contentDescription = if (tosses.isEmpty()) "Coin" else if (tosses[0]) "Heads" else "Tails" },
            contentAlignment = Alignment.Center,
        ) {
            // The back is upside down on the turned coin, so it is written upside down.
            Text(if (heads) "H" else "T", fontSize = 64.sp, fontWeight = FontWeight.Black, color = Color(0xFF7A4B00), modifier = Modifier.graphicsLayer { rotationX = if (heads) 0f else 180f }.clearAndSetSemantics {})
        }
    }
    MainButton("Toss", Icons.Default.Paid, onClick = ::toss)
    if (tosses.isNotEmpty()) {
        val heads = tosses.count { it }
        val run = tosses.takeWhile { it == tosses[0] }.size
        AnswerCard("It shows", if (tosses[0]) "Heads" else "Tails", if (run > 1) "$run in a row, which has a chance of 1 in ${1L shl (run - 1).coerceAtMost(60)}" else null)
        AnswerTiles(listOf("Heads" to "$heads", "Tails" to "${tosses.size - heads}"))
        Balls(tosses.take(24).map { if (it) "H" else "T" }, small = true)
    }
}

@Composable
private fun NumbersTab(form: ToolForm) {
    var drawn by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    var draws by rememberSaveable { mutableIntStateOf(0) }
    val from = form.number("from")?.takeIf { abs(it) < 1e15 }?.toLong()
    val to = form.number("to")?.takeIf { abs(it) < 1e15 }?.toLong()
    val count = form["count"].trim().toIntOrNull()
    val again = form["again"] == "1"
    val problem = when {
        from == null || to == null || count == null -> null
        to < from -> "It has to be larger than the smallest"
        else -> null
    }
    val many = when {
        count == null -> null
        count !in 1..100 -> "From 1 to 100"
        !again && from != null && to != null && to >= from && count > to - from + 1 -> "There are only ${to - from + 1} different numbers"
        else -> null
    }
    val ready = from != null && to != null && count != null && problem == null && many == null
    val tap = rememberTap()
    if (drawn.isNotEmpty()) {
        Balls(drawn.map { "$it".replace('-', '−') }, replay = draws)
        AnswerTiles(listOf("In order" to drawn.sorted().joinToString(" ").replace('-', '−'), "Sum" to "${drawn.sum()}".replace('-', '−')), perRow = 1)
    }
    MainButton("Draw", Icons.Default.Refresh, enabled = ready) {
        tap()
        drawn = chance.numbers(from!!, to!!, count!!, !again)
        draws++
    }
    ToolEntries(
        form,
        Entry("from", "Smallest", keyboard = KeyboardType.Decimal), Entry("to", "Largest", keyboard = KeyboardType.Decimal, error = problem),
        Entry("count", "How many", keyboard = KeyboardType.Number, error = many),
    )
    ChoiceCard(null, listOf("All different", "Repeats allowed"), if (again) 1 else 0) { form["again"] = "$it" }
}

@Composable
private fun LotsTab(form: ToolForm) {
    val names = form["names"].split(',', '\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
    var order by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var draws by rememberSaveable { mutableIntStateOf(0) }
    var lit by remember { mutableIntStateOf(0) }
    var spinning by remember { mutableStateOf(false) }
    val moving = decorativeMotion()
    val tap = rememberTap()
    // The choice runs round the names, slower and slower, before it settles.
    LaunchedEffect(draws) {
        val end = names.indexOf(order.firstOrNull())
        if (draws == 0 || end < 0 || !moving || names.size < 2) return@LaunchedEffect
        spinning = true
        val steps = names.size * maxOf(2, 14 / names.size) + end
        for (i in 0..steps) {
            lit = i % names.size
            delay(35 + 190L * i * i / (steps * steps))
        }
        spinning = false
    }
    ToolEntries(form, Entry("names", "Names or things", "Separated by commas", keyboard = KeyboardType.Text, capitals = KeyboardCapitalization.Words, lines = 4))
    MainButton("Draw", Icons.Default.Shuffle, enabled = names.isNotEmpty() && !spinning) {
        tap()
        order = chance.shuffled(names)
        draws++
    }
    if (order.isEmpty()) ToolNote("One name is drawn, and the others are put in a random order after it.")
    else if (spinning) AnswerCard("Drawing", names.getOrElse(lit) { "" })
    else {
        AnswerCard("Drawn", order[0])
        if (order.size > 1) {
            SectionTitle("Then")
            AnswerLines(order.drop(1).mapIndexed { i, name -> Line("${i + 2}", name) })
        }
    }
}

/** Short texts on round tokens, which drop in one after another with every new [replay]. */
@Composable
private fun Balls(texts: List<String>, small: Boolean = false, replay: Int = 0) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    val spring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, if (small) Alignment.Start else Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        texts.forEachIndexed { i, t ->
            val p = remember(replay) { Animatable(if (small || !moving) 1f else 0f) }
            LaunchedEffect(p) {
                delay(70L * i)
                p.animateTo(1f, spring)
            }
            val (fill, ink) = when {
                small -> scheme.surfaceContainerHigh to scheme.onSurface
                i % 3 == 0 -> scheme.primary to scheme.onPrimary
                i % 3 == 1 -> scheme.tertiary to scheme.onTertiary
                else -> scheme.secondary to scheme.onSecondary
            }
            Surface(shape = CircleShape, color = fill, contentColor = ink, modifier = Modifier.graphicsLayer {
                scaleX = p.value.coerceAtLeast(0f)
                scaleY = scaleX
                translationY = (p.value - 1) * 60.dp.toPx()
            }) {
                Box(Modifier.padding(horizontal = if (small) 10.dp else 14.dp), contentAlignment = Alignment.Center) {
                    // The hidden spacer makes short texts as wide as they are high.
                    Spacer(Modifier.size(if (small) 16.dp else 32.dp, if (small) 34.dp else 60.dp))
                    Text(t, style = if (small) MaterialTheme.typography.labelLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
