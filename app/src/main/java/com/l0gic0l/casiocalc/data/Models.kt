package com.l0gic0l.casiocalc.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.l0gic0l.casiocalc.math.graph.LetterRange
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.eval.Memory
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.format.Formatter
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * How everything is stored. Fields still at their default are left out, and a value this version does
 * not know, such as a choice added by a newer one, falls back to the default instead of failing.
 */
val StateJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
    coerceInputValues = true
}

enum class GraphType(val label: String, val variable: String) {
    Y("Y=", "X"), R("r=", "θ"), PARAM("Parm", "T"), X("X=", "Y"),
}

/** What a Y or X has to be to the function: on it, or on one side of it. */
enum class Relation(val sign: String, val spoken: String, val less: Boolean = false, val strict: Boolean = false) {
    EQUAL("=", "equal to"), LESS("<", "less than", less = true, strict = true), AT_MOST("≤", "at most", less = true), GREATER(">", "greater than", strict = true), AT_LEAST("≥", "at least"),
}

/** One graph function slot (Y1, Y2 …). Immutable; edits replace the slot. */
data class GraphFunction(
    val type: GraphType = GraphType.Y,
    val expr: MathRow = MathRow(),
    /** Second expression (Yt) for parametric graphs. */
    val expr2: MathRow = MathRow(),
    val colorIndex: Int = 0,
    val enabled: Boolean = true,
    /** What was chosen; [side] is what counts. */
    val relation: Relation = Relation.EQUAL,
) {
    /** Only Y= and X= graphs have two sides. */
    val sided get() = type == GraphType.Y || type == GraphType.X
    val side get() = if (sided) relation else Relation.EQUAL
    val isEmpty get() = expr.isEmpty && (type != GraphType.PARAM || expr2.isEmpty)
}

@Serializable
data class ViewWindow(
    val xmin: Double = -6.3,
    val xmax: Double = 6.3,
    val xscl: Double = 1.0,
    val ymin: Double = -6.3,
    val ymax: Double = 6.3,
    val yscl: Double = 1.0,
    val tmin: Double = 0.0,
    val tmax: Double = 2 * Math.PI,
    val tstep: Double = Math.PI / 60,
)

@Serializable
data class TableRange(val start: Double = 1.0, val end: Double = 5.0, val step: Double = 1.0)

@Serializable
data class StatSettings(
    val xList: Int = 1,
    val yList: Int = 2,
    /** 0 means every value counts once. */
    val freqList: Int = 0,
)

/** Size of the Run-Matrix display text. */
enum class TextScale(val label: String, val factor: Float) { SMALL("Small", 0.85f), MEDIUM("Medium", 1f), LARGE("Large", 1.2f) }

/** Corners of the keypad's keys. */
enum class KeyShape(val label: String) { ROUNDED("Rounded"), PILL("Pill"), SQUARE("Square") }

/** Gap between keys. */
enum class KeySpacing(val label: String, val dp: Float) { TIGHT("Tight", 3f), NORMAL("Normal", 6f), ROOMY("Roomy", 10f) }

/** Height of the keypad relative to the default. */
enum class KeypadSize(val label: String, val factor: Float) { COMPACT("Compact", 0.86f), NORMAL("Normal", 1f), TALL("Tall", 1.12f) }

/**
 * Theme colour when wallpaper colours are off: the default blue palette turned round the colour
 * wheel. [CUSTOM] turns it by [UiPrefs.customHue] instead.
 */
enum class AccentColor(val label: String, val hueShift: Float) {
    BLUE("Blue", 0f), TEAL("Teal", -48f), GREEN("Green", -92f), ORANGE("Orange", 168f), ROSE("Rose", 118f), PURPLE("Purple", 50f),
    CYAN("Cyan", -28f), LIME("Lime", -130f), AMBER("Amber", -176f), RED("Red", 138f), PINK("Pink", 92f), CUSTOM("Custom", 0f),
}

/** The screen the app opens on. */
enum class StartScreen(val label: String, val route: String) { MENU("Main menu", "menu"), RUN("Run-Matrix", "run") }

/** Width of graph lines. */
enum class LineWeight(val label: String, val dp: Float) { THIN("Thin", 1.5f), NORMAL("Normal", 2.5f), THICK("Thick", 4f) }

@Serializable
data class UiPrefs(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Black backgrounds in the dark theme. */
    val pureBlack: Boolean = false,
    /** Drifting particles on the main menu. (The name is kept so saved settings carry over.) */
    val particles: Boolean = true,
    /**
     * A burst of sparks when a Run-Matrix answer appears. Null in settings saved before this had a
     * switch of its own, when [particles] covered both; see [answerSparkles].
     */
    val resultParticles: Boolean? = null,
    /** Turns off particles and decorative motion. */
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    /** Key clicks, which also need the system Touch sounds setting on. */
    val keySound: Boolean = true,
    /** Show each key's SHIFT function in small print above the key. */
    val keyHints: Boolean = true,
    val displaySize: TextScale = TextScale.MEDIUM,
    val keepScreenOn: Boolean = false,
    val graphGrid: Boolean = true,
    val graphAxes: Boolean = true,
    val graphLabels: Boolean = true,
    val graphLine: LineWeight = LineWeight.NORMAL,
    val keyShape: KeyShape = KeyShape.ROUNDED,
    val keySpacing: KeySpacing = KeySpacing.NORMAL,
    val keyLabels: TextScale = TextScale.MEDIUM,
    val keypadSize: KeypadSize = KeypadSize.NORMAL,
    val accent: AccentColor = AccentColor.BLUE,
    val startScreen: StartScreen = StartScreen.MENU,
    /** Show the value of a simple calculation under the Run-Matrix input while typing. */
    val livePreview: Boolean = true,
    /** Ids of the sub-apps taken off the main menu; see the registry in ui/menu/SubApps.kt. */
    val hiddenApps: Set<String> = emptySet(),

    // Look
    /** Degrees the default palette is turned by when [accent] is CUSTOM. */
    val customHue: Float = 0f,
    val palette: PaletteStyle = PaletteStyle.VIBRANT,
    val contrast: Contrast = Contrast.NORMAL,
    val corners: Corners = Corners.ROUND,
    val iconShape: IconShape = IconShape.MIXED,
    val mathFont: MathFont = MathFont.SANS,
    val digitGroups: DigitGroups = DigitGroups.OFF,

    // Motion
    val motion: MotionStyle = MotionStyle.BOUNCY,
    val motionSpeed: MotionSpeed = MotionSpeed.NORMAL,
    val transition: ScreenTransition = ScreenTransition.GROW,
    val answerMotion: AnswerMotion = AnswerMotion.POP,
    /** Null in settings saved before there was a choice; [particles] then decides. See [menuBackground]. */
    val background: MenuBackground? = null,
    /** Confetti for a few well-known answers, such as 42. */
    val celebrate: Boolean = true,
    /** Curves draw themselves from left to right when a graph opens. */
    val graphDrawIn: Boolean = true,

    // Main menu
    val menuLayout: MenuLayout = MenuLayout.TILES,
    /** The small 1-9, A-Z on each tile, as on the calculator. */
    val menuNumbers: Boolean = true,
    /** Each section of the menu in a colour of its own. */
    val sectionColours: Boolean = true,
    /** Sub-apps pinned to the top of the menu, in the order they were pinned. */
    val favourites: List<String> = emptyList(),
    /** Id of the sub-app to open on; read it through [startId]. */
    val startApp: String = "",

    // Keypad
    val keyPress: KeyPress = KeyPress.MORPH,
    val keyColours: KeyColours = KeyColours.TONAL,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,

    // Run-Matrix, tools and screen
    val historyTap: HistoryTap = HistoryTap.EDIT,
    val historyLimit: Int = 60,
    /** Significant figures in the toolbox's results. */
    val toolDigits: Int = 6,
    val toolUnits: UnitSystem = UnitSystem.METRIC,
    val screenLock: ScreenLock = ScreenLock.AUTO,
) {
    val answerSparkles get() = resultParticles ?: particles
    val menuBackground get() = background ?: if (particles) MenuBackground.SPARKS else MenuBackground.NONE
    val showHomeParticles get() = menuBackground == MenuBackground.SPARKS && !reduceMotion
    val showResultParticles get() = answerSparkles && !reduceMotion
    val accentHue get() = if (accent == AccentColor.CUSTOM) customHue else accent.hueShift

    /** Id of the sub-app to open on, or empty for the main menu. [startScreen] is what 1.0.0 stored. */
    val startId get() = startApp.ifEmpty { if (startScreen == StartScreen.RUN) "run" else "" }

    fun startingOn(id: String) = copy(startApp = id, startScreen = StartScreen.MENU)
}

/** A finished Run-Matrix calculation. S⇔D flips [decimal]. */
class HistoryEntry(val input: MathRow, val value: Value, val style: Formatter.Style, decimal: Boolean = false) {
    /** Stable key for lists. */
    val id: Long = nextId.getAndIncrement()
    var decimal by mutableStateOf(decimal)

    /** True until the entry has been shown once, so only new answers animate in. */
    var fresh = false

    private companion object {
        val nextId = java.util.concurrent.atomic.AtomicLong()
    }
}

/** [Memory] whose changes are observable from Compose and trigger saving. */
class AppMemory(private val onChange: () -> Unit) : Memory() {
    var version by mutableIntStateOf(0)
        private set

    override fun changed() {
        version++
        onChange()
    }

    // Reading memory also reads [version], so any screen showing memory redraws after a store.
    override fun getVar(name: String): Value = version.let { super.getVar(name) }
    override fun getMatrix(c: Char): Value.Mat? = version.let { super.getMatrix(c) }
    override fun getList(n: Int): Value.Lst? = version.let { super.getList(n) }
}

@Serializable
data class HistoryDto(val input: List<NodeDto>, val value: ValueDto, val style: String = "AUTO", val decimal: Boolean = false)

@Serializable
data class GraphDto(val type: String, val expr: List<NodeDto>, val expr2: List<NodeDto> = emptyList(), val color: Int, val enabled: Boolean, val relation: Relation = Relation.EQUAL)

/** What was typed into one formula-screen field, and the unit chosen for it ("" means the default). */
@Serializable
data class ToolField(val text: String = "", val unit: String = "")

/** The Resistor codes screen: band count and colours (by [com.l0gic0l.casiocalc.math.tools.BandColour] name), SMD code and standard-value inputs. */
@Serializable
data class ResistorState(
    val bands: Int = 4,
    val colours: List<String> = listOf("YELLOW", "VIOLET", "RED", "GOLD"),
    val tolerance: String = "GOLD",
    val smd: String = "472",
    val target: String = "5k",
    val series: Int = 24,
)

/** The IEEE 754 screen: the format (by [com.l0gic0l.casiocalc.math.tools.FloatFormat] name) and what was typed, a decimal or 0x hex. */
@Serializable
data class FloatState(val format: String = "SINGLE", val input: String = "0.1")

/** Where the Sun & moon screen computes for; a place typed in or read from the device, Greenwich by default. */
@Serializable
data class SunLocation(val lat: Double = 51.4779, val lon: Double = -0.0015, val name: String = "Greenwich")

@Serializable
data class SavedState(
    val settings: Settings = Settings(),
    val prefs: UiPrefs = UiPrefs(),
    val variables: Map<String, ValueDto> = emptyMap(),
    val matrices: Map<String, ValueDto> = emptyMap(),
    val lists: Map<String, ValueDto> = emptyMap(),
    val ans: ValueDto? = null,
    val history: List<HistoryDto> = emptyList(),
    val graphs: List<GraphDto> = emptyList(),
    val viewWindow: ViewWindow = ViewWindow(),
    val letterRanges: Map<String, LetterRange> = emptyMap(),
    val table: TableRange = TableRange(),
    val stat: StatSettings = StatSettings(),
    val simUnknowns: Int = 2,
    val simCoefficients: List<ValueDto> = emptyList(),
    val polyDegree: Int = 2,
    val polyCoefficients: List<ValueDto> = emptyList(),
    val solverEquation: List<NodeDto> = emptyList(),
    val integrand: List<NodeDto> = emptyList(),
    val integralLower: List<NodeDto> = emptyList(),
    val integralUpper: List<NodeDto> = emptyList(),
    val integralDefinite: Boolean = false,
    val derivFunction: List<NodeDto> = emptyList(),
    val derivOrder: Int = 1,
    val derivAt: List<NodeDto> = emptyList(),
    val derivAtEnabled: Boolean = false,
    val tools: Map<String, Map<String, ToolField>> = emptyMap(),
    val resistor: ResistorState = ResistorState(),
    val ieee754: FloatState = FloatState(),
    val sunLocation: SunLocation = SunLocation(),
    val formValues: Map<String, ValueDto> = emptyMap(),
    val formRows: Map<String, List<NodeDto>> = emptyMap(),
    val formChoices: Map<String, Int> = emptyMap(),
)
