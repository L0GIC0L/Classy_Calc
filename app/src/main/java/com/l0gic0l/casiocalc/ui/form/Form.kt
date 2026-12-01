package com.l0gic0l.casiocalc.ui.form

import androidx.compose.runtime.Composable
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.dimError
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import kotlin.math.floor

/*
 * The modes that are filled in like a form (Financial, Distribution, Stat Tests, Inequality,
 * Vector, Triangle, Convert) describe their inputs and results with these classes, and
 * FormScreen draws them: a cell per input that opens the calculator keypad, choices as
 * segmented buttons or menus, and a card with the results.
 */

/** What a field holds. Numbers are stored as values; lists and matrices as the row typed (List 1, Mat A …). */
enum class FieldKind { NUMBER, LIST, MATRIX }

class FormField(
    /** Storage key. Fields in different tabs may share a key, and so a value. */
    val key: String,
    /** Short name beside the cell: n, I%, x̄. */
    val label: String,
    /** Longer name for the editor's title and TalkBack. */
    val description: String = label,
    val default: Value? = Value.of(0),
    val kind: FieldKind = FieldKind.NUMBER,
    /** Starting row for list and matrix fields, such as List 1. */
    val defaultRow: MathRow? = null,
    /** May be left empty (EXE on an empty line or a long press empties it). */
    val optional: Boolean = false,
    /** Shows a Solve button that works this field out from the others. */
    val solvable: Boolean = false,
)

class FormChoice(val key: String, val label: String, val options: List<String>, val default: Int = 0)

/** Where a form keeps its values; the view model in the app, a map in tests. */
interface FormStore {
    fun value(key: String): Value?
    fun row(key: String): MathRow?
    fun choice(key: String): Int?
    fun evaluate(row: MathRow): Value
    val settings: Settings
}

/** The current inputs, read by a tab's choices, fields and calculation. */
class FormInput(private val store: FormStore, val solveFor: FormField? = null) {
    val settings get() = store.settings

    fun choice(c: FormChoice): Int = (store.choice(c.key) ?: c.default).coerceIn(0, c.options.lastIndex)

    /** The field's value, or null when an optional field is empty. */
    fun value(f: FormField): Value? = when (f.kind) {
        FieldKind.NUMBER -> store.value(f.key) ?: f.default.takeUnless { f.optional }
        else -> rowOf(f)?.let { store.evaluate(it) }
    }

    /** The row behind a list or matrix field. */
    fun rowOf(f: FormField): MathRow? = (store.row(f.key) ?: f.defaultRow)?.takeUnless { it.isEmpty }

    fun optReal(f: FormField): Real? = when (val v = value(f)) {
        null -> null
        is Value.Num -> if (v.z.isReal) v.z.re else argError("${f.label} must be a real number")
        else -> argError("${f.label} must be a number")
    }

    fun real(f: FormField): Real = optReal(f) ?: argError("${f.label} is empty")
    fun optNum(f: FormField): Double? = optReal(f)?.toDouble()
    fun num(f: FormField): Double = real(f).toDouble()

    fun whole(f: FormField): Double = num(f).also { if (it != floor(it)) argError("${f.label} must be a whole number") }

    fun optList(f: FormField): List<Double>? = when (val v = value(f)) {
        null -> null
        is Value.Lst -> v.items.map { if (it.isReal) it.re.toDouble() else argError("${f.label} must hold real numbers") }
        else -> dimError("${f.label} must be a list")
    }

    fun list(f: FormField): List<Double> = optList(f) ?: argError("${f.label} is empty")

    fun matrix(f: FormField): Value.Mat = value(f) as? Value.Mat ?: dimError("${f.label} must be a matrix")
}

/** One line of a result. */
sealed interface Line {
    /** label = value, with an optional caption under the label. */
    class Item(val label: String, val value: Value, val caption: String? = null) : Line
    class Text(val label: String, val text: String) : Line
    /** A line of text and values run together, such as −1 < x < 2. Parts are Strings or Values. */
    class Parts(val parts: List<Any>) : Line
    class Heading(val text: String) : Line
}

class FormResult(
    val lines: List<Line> = emptyList(),
    val message: String? = null,
    /** Values written back into fields, such as the one a Solve button worked out. */
    val updates: Map<FormField, Value> = emptyMap(),
)

fun item(label: String, x: Double, caption: String? = null) = Line.Item(label, Value.of(Complex.approx(x)), caption)
fun item(label: String, x: Real) = Line.Item(label, Value.of(x))

class FormTab(
    val title: String,
    val choices: (FormInput) -> List<FormChoice> = { emptyList() },
    val fields: (FormInput) -> List<FormField> = { emptyList() },
    /** A hint shown under the fields. */
    val note: (FormInput) -> String? = { null },
    /** The button that runs [compute]; null for none (solve buttons only, or a [live] tab). */
    val action: String? = "Calculate",
    /** Work the result out on every change instead of on a button. */
    val live: Boolean = false,
    /** Anything else drawn above the choices. */
    val header: (@Composable () -> kotlin.Unit)? = null,
    val compute: (FormInput) -> FormResult = { FormResult() },
)

/** Runs a calculation, turning errors into a message the way the calculator shows them. */
fun runForm(tab: FormTab, input: FormInput): FormResult = try {
    tab.compute(input)
} catch (e: CalcException) {
    FormResult(message = if (e.detail != null) "${e.kind.message}: ${e.detail}" else e.kind.message)
} catch (e: ArithmeticException) {
    FormResult(message = ErrorKind.MATH.message)
} catch (e: IllegalArgumentException) {
    FormResult(message = ErrorKind.MATH.message)
}

/** An input row for a number such as 6.62607015E−34, keeping every digit. */
fun numberRow(v: Double): MathRow {
    val text = if (v == floor(v) && kotlin.math.abs(v) < 1e15) v.toLong().toString() else v.toString()
    val nodes = ArrayList<Node>()
    val mantissa = text.substringBefore('E')
    val exponent = text.substringAfter('E', "")
    fun digits(s: String) = s.forEach { c ->
        nodes += when (c) {
            '-' -> TokenNode(Tokens.NEG)
            '.' -> TokenNode(Tokens.POINT)
            else -> TokenNode(Tokens.digit(c - '0'))
        }
    }
    digits(mantissa.removeSuffix(".0"))
    if (exponent.isNotEmpty()) {
        nodes += TokenNode(Tokens.EXP10)
        digits(exponent)
    }
    return MathRow(nodes)
}
