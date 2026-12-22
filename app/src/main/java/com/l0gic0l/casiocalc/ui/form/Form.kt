package com.l0gic0l.casiocalc.ui.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.casiocalc.math.CalcException
import com.l0gic0l.casiocalc.math.ErrorKind
import com.l0gic0l.casiocalc.math.argError
import com.l0gic0l.casiocalc.math.dimError
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.editor.Node
import com.l0gic0l.casiocalc.math.editor.TokenNode
import com.l0gic0l.casiocalc.math.editor.Tokens
import com.l0gic0l.casiocalc.math.eval.Settings
import com.l0gic0l.casiocalc.math.mathError
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Real
import com.l0gic0l.casiocalc.math.num.Value
import java.time.LocalDate
import kotlin.math.floor

/*
 * The modes that are filled in like a form (Financial, Distribution, Stat Tests, Inequality,
 * Vector, Triangle, Convert) describe their inputs and results with these classes, and
 * FormScreen draws them: rows in rounded cards that open the calculator keypad, choices as connected
 * buttons or menus, and the answer on coloured cards.
 */

/**
 * What a field holds. Numbers are stored as values; lists and matrices as the row typed (List 1,
 * Mat A …) so they follow later edits; dates as a day number, picked from a calendar.
 */
enum class FieldKind { NUMBER, LIST, MATRIX, DATE }

class FormField(
    /** Storage key. Fields in different tabs may share a key, and so a value. */
    val key: String,
    /** The symbol: n, I%, x̄. */
    val label: String,
    /** The editor's title and what TalkBack reads. */
    val description: String = label,
    val default: Value? = Value.of(0),
    val kind: FieldKind = FieldKind.NUMBER,
    /** Starting row for list and matrix fields, such as List 1. */
    val defaultRow: MathRow? = null,
    /** May be left empty (EXE on an empty line or a long press empties it). */
    val optional: Boolean = false,
    /** A few words under the symbol saying what it is: "present value". */
    val hint: String? = null,
    /** Consecutive fields with the same group share a card, titled with the group's name. */
    val group: String? = null,
    /** What a date is until one is picked. */
    val defaultDate: () -> LocalDate = LocalDate::now,
) {
    /** The same field (same key, so same value) shown in another group. */
    fun inGroup(name: String?) = FormField(key, label, description, default, kind, defaultRow, optional, hint, name, defaultDate)
}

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
class FormInput(private val store: FormStore) {
    val settings get() = store.settings

    fun choice(c: FormChoice): Int = (store.choice(c.key) ?: c.default).coerceIn(0, c.options.lastIndex)

    /** The field's value, or null when an optional field is empty. */
    fun value(f: FormField): Value? = when (f.kind) {
        FieldKind.NUMBER, FieldKind.DATE -> store.value(f.key) ?: f.default.takeUnless { f.optional }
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

    /** A date field's day; its default until one is picked. */
    fun date(f: FormField): LocalDate =
        (store.value(f.key) as? Value.Num)?.let { LocalDate.ofEpochDay(it.z.re.toDouble().toLong()) } ?: f.defaultDate()
}

/** One line of a result. */
sealed interface Line {
    /** A labelled value, with an optional caption under the label. */
    class Item(val label: String, val value: Value, val caption: String? = null) : Line
    class Text(val label: String, val text: String, val caption: String? = null) : Line
    /** Text and maths run together, such as −1 < x < 2. Parts are Strings, Values or MathRows. */
    class Parts(val parts: List<Any>) : Line
    class Heading(val text: String) : Line
    /** The key numbers, shown large side by side (one to three of them). */
    class Tiles(val items: List<Item>) : Line
    /** A picture of the answer. */
    class Figure(val content: @Composable () -> Unit) : Line
}

fun tiles(vararg items: Line.Item) = Line.Tiles(items.toList())

class FormResult(
    val lines: List<Line> = emptyList(),
    /** A remark shown above the lines, such as "Two triangles fit". */
    val message: String? = null,
    /** Set when the calculation failed; [message] then holds what went wrong. */
    val error: Boolean = false,
    /** Values written back into fields, such as the unknown a TVM solve worked out. */
    val updates: Map<FormField, Value> = emptyMap(),
)

fun item(label: String, x: Double, caption: String? = null) = Line.Item(label, Value.of(Complex.approx(x)), caption)
fun item(label: String, x: Real, caption: String? = null) = Line.Item(label, Value.of(x), caption)

class FormTab(
    val title: String,
    /** Shown in the tab row when a mode has three tabs or fewer. */
    val icon: ImageVector? = null,
    val choices: (FormInput) -> List<FormChoice> = { emptyList() },
    val fields: (FormInput) -> List<FormField> = { emptyList() },
    /** The field the calculation fills in, marked as the unknown (TVM's Solve for). */
    val answer: (FormInput) -> FormField? = { null },
    /** A hint shown under the fields. */
    val note: (FormInput) -> String? = { null },
    /** The button that runs [compute]; null for none (a [live] tab, or a list such as Constants). */
    val action: String? = "Calculate",
    /** Work the result out on every change instead of on a button. */
    val live: Boolean = false,
    /** Anything drawn above the choices: a picture of the problem, or a whole custom list. */
    val header: (@Composable (FormInput) -> Unit)? = null,
    val compute: (FormInput) -> FormResult = { FormResult() },
)

/** Runs a calculation, turning errors into a message the way the calculator shows them. */
fun runForm(tab: FormTab, input: FormInput): FormResult = try {
    tab.compute(input).also { it.checkRange() }
} catch (e: CalcException) {
    FormResult(message = if (e.detail != null) "${e.kind.message}: ${e.detail}" else e.kind.message, error = true)
} catch (e: ArithmeticException) {
    FormResult(message = ErrorKind.MATH.message, error = true)
} catch (e: IllegalArgumentException) {
    FormResult(message = ErrorKind.MATH.message, error = true)
}

/** An answer too large for a number, or none at all, is an error like any other. */
private fun FormResult.checkRange() {
    val shown = lines.flatMap { line ->
        when (line) {
            is Line.Item -> listOf(line.value)
            is Line.Tiles -> line.items.map { it.value }
            is Line.Parts -> line.parts.filterIsInstance<Value>()
            else -> emptyList()
        }
    }
    for (v in shown + updates.values) {
        val numbers = when (v) {
            is Value.Num -> listOf(v.z)
            is Value.Lst -> v.items
            is Value.Mat -> v.cells
        }
        if (numbers.any { !it.re.toDouble().isFinite() || !it.im.toDouble().isFinite() }) mathError("overflow")
    }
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
