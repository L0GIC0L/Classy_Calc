package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.Codec
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.TableRange
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.data.ViewWindow
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.editor.MathRow
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Complex
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.basen.BaseNScreen
import com.l0gic0l.casiocalc.ui.components.NumberFields
import com.l0gic0l.casiocalc.ui.equation.EquationScreen
import com.l0gic0l.casiocalc.ui.graph.GraphListScreen
import com.l0gic0l.casiocalc.ui.graph.GraphViewScreen
import com.l0gic0l.casiocalc.ui.graph.TableScreen
import com.l0gic0l.casiocalc.ui.graph.windowEntry
import com.l0gic0l.casiocalc.ui.matrix.MatrixScreen
import com.l0gic0l.casiocalc.ui.recursion.RecursionScreen
import com.l0gic0l.casiocalc.ui.run.RunScreen
import com.l0gic0l.casiocalc.ui.stat.StatScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The modes with tables and editors of their own. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ClassicModesTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val vm by lazy {
        CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply { updatePrefs { UiPrefs(dynamicColor = false) } }
    }

    private fun show(content: @Composable () -> Unit) {
        compose.setContent { CasioCalcTheme(mode = ThemeMode.LIGHT, dynamicColor = false) { content() } }
        compose.waitForIdle()
    }

    private fun spoken(text: String) = compose.onAllNodes(hasContentDescription(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    private fun shown(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    /** Taps the thing on the page described as [what], scrolling to it first. */
    private fun open(what: String) {
        compose.onNodeWithContentDescription(what).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun press(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
        compose.waitForIdle()
    }

    /** Presses keys of the keypad, by what is written on them, then EXE. */
    private fun type(vararg keys: String) {
        for (k in keys) compose.onNode(hasText(k) and hasClickAction()).performClick()
        compose.onNodeWithContentDescription("Execute").performClick()
        compose.waitForIdle()
    }

    @Test fun simultaneousEquationsAreTypedInAndSolved() {
        show { EquationScreen(vm, {}) }
        open("Row 1 a1: 0")
        // 2x₁ + 3x₂ = 12 and x₁ + x₂ = 5; EXE goes on to the next cell and closes the keypad after the last.
        type("2"); type("3"); type("1", "2"); type("1"); type("1"); type("5")
        assertFalse(spoken("Execute"))
        press("Solve")
        assertTrue(spoken("x₁ = 3"))
        assertTrue(spoken("x₂ = 2"))
        assertTrue(spoken("Two lines that cross at (3, 2)"))
        // The answer goes when the question changes.
        compose.onNodeWithContentDescription("More: Unknowns").performScrollTo().performClick()
        compose.waitForIdle()
        assertFalse(spoken("x₁ = 3"))
        assertTrue(spoken("Row 3 b"))
    }

    @Test fun parallelLinesHaveNoSolution() {
        listOf(0 to 1L, 1 to 2L, 2 to 3L, 7 to 2L, 8 to 4L, 9 to 1L).forEach { (i, v) -> vm.simCoefficients[i] = Value.of(v) }
        show { EquationScreen(vm, {}) }
        press("Solve")
        assertTrue(spoken("No solution"))
        assertTrue(spoken("Two lines that do not cross at one point"))
    }

    @Test fun rootsOfAPolynomial() {
        listOf(1L, 0L, -4L).forEachIndexed { i, v -> vm.polyCoefficients[i] = Value.of(v) }
        show { EquationScreen(vm, {}) }
        compose.onNodeWithText("Polynomial").performClick()
        compose.waitForIdle()
        assertTrue(spoken("x² − 4 = 0"))
        press("Solve")
        assertTrue(spoken("x₁ = −2"))
        assertTrue(spoken("x₂ = 2"))
        assertTrue(spoken("Curve of the polynomial with its real roots marked"))
        // x² + 4 has only imaginary ones.
        open("Coefficient c: −4")
        type("AC", "4")
        assertFalse(spoken("x₁ = −2"))
        press("Solve")
        assertTrue(spoken("x₁ = 2i"))
        assertTrue(shown("The curve does not meet the x axis: no root is real."))
    }

    @Test fun theSolverFindsOneVariable() {
        vm.solverEquation = row("X²=2X+3")
        vm.memory.setVar("X", Value.of(5))
        show { EquationScreen(vm, {}) }
        compose.onNodeWithText("Solver").performClick()
        press("Solve")
        assertTrue(spoken("X = 3"))
        assertTrue(spoken("Lft = 9"))
        assertTrue(spoken("Value of X: 3"))
        assertTrue(spoken("Curves of both sides of the equation, which meet at X = 3"))
    }

    @Test fun aSequenceIsTypedInAndAddedUp() {
        show { RecursionScreen(vm, {}) }
        open("aₙ₊₁: empty")
        // Each term is twice the last. A rule for the next term leads on to the first one.
        compose.onNodeWithContentDescription("aₙ").performClick()
        type("×", "2")
        type("1")
        press("Table")
        assertTrue(spoken("Σaₙ = 1023"))
        assertTrue(spoken("Chart of the terms from n = 1 to 10"))
        assertTrue(spoken("512"))
        // What was typed is kept: it survives saving, with the keys of this mode in it.
        val rule = vm.formRows.getValue("rec.a")
        assertEquals("aₙ×2", RowText.linear(Codec.decode(Codec.encode(rule))))
        press("Clear")
        assertTrue(spoken("aₙ₊₁: empty"))
        assertFalse(spoken("Σaₙ"))
    }

    @Test fun aSequenceThatFailsSaysSo() {
        vm.formRows["rec.a"] = row("1/0")
        show { RecursionScreen(vm, {}) }
        press("Table")
        assertTrue(compose.onAllNodesWithText("Math ERROR", substring = true).fetchSemanticsNodes().isNotEmpty())
    }

    // ---- Graph and Table ----------------------------------------------------------------------

    @Test fun aFunctionIsTypedInAndDrawn() {
        show { GraphListScreen(vm, {}, {}, {}, {}) }
        assertTrue(shown("No graphs yet"))
        open("Y1: empty")
        type("X,θ,T", "x²")
        assertFalse(spoken("Execute"))
        assertTrue(spoken("Y1 = X^2"))
        assertTrue(shown("1 graph"))
        compose.onNodeWithContentDescription("Draw graph 1").performClick()
        compose.waitForIdle()
        assertFalse(vm.graphFunctions[0].enabled)
        assertTrue(shown("No graphs yet"))
    }

    @Test fun aFunctionChangesKindAndColour() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        show { GraphListScreen(vm, {}, {}, {}, {}) }
        open("Y1: kind and colour")
        compose.onNodeWithContentDescription("Colour 3").performClick()
        compose.waitForIdle()
        assertEquals(2, vm.graphFunctions[0].colorIndex)
        compose.onNodeWithText("X and Y = f(T)").performClick()
        compose.waitForIdle()
        assertEquals(GraphType.PARAM, vm.graphFunctions[0].type)
        assertTrue(spoken("Yt1: empty"))
    }

    /** A zoom ends exactly where it was meant to, however the picture travels there. */
    @Test fun zoomingInHalvesTheWindow() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        vm.updateViewWindow(ViewWindow(xmin = -8.0, xmax = 8.0, ymin = -8.0, ymax = 8.0))
        show { GraphViewScreen(vm, {}) }
        compose.onNodeWithText("Zoom").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Zoom in ×2").performClick()
        compose.waitForIdle()
        assertEquals(8.0, vm.viewWindow.xmax - vm.viewWindow.xmin, 1e-9)
        assertEquals(8.0, vm.viewWindow.ymax - vm.viewWindow.ymin, 1e-9)
    }

    @Test fun theTwoGraphsThatCrossAreChosen() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        vm.setGraphFunction(1, GraphFunction(GraphType.Y, row("X+2"), colorIndex = 1))
        vm.setGraphFunction(2, GraphFunction(GraphType.Y, row("3X"), colorIndex = 2))
        show { GraphViewScreen(vm, {}) }
        compose.onNodeWithText("G-Solv").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Intersection").performClick()
        compose.waitForIdle()
        open("Y1 = X^2")
        compose.onNodeWithText("OK").assertIsNotEnabled()
        open("Y2 = X+2")
        compose.onNodeWithText("OK").performClick()
        // They cross at (−1, 1) and (2, 4).
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("X=−1", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun aWindowThatMakesNoSenseIsRefused() {
        val entry = windowEntry(ViewWindow(xmin = -8.0, xmax = 8.0, ymin = -8.0, ymax = 8.0))
        show { NumberFields(entry, 3) }
        assertNull(entry.wrong)
        compose.onNodeWithContentDescription("Xmax").performTextReplacement("-9")
        compose.waitForIdle()
        assertTrue(shown("Xmin must be less than Xmax."))
        compose.onNodeWithContentDescription("Xmax").performTextReplacement("1o")
        compose.waitForIdle()
        // Without a number in every field there is nothing to take.
        assertNull(entry.numbers)
        compose.onNodeWithContentDescription("Xmax").performTextReplacement("10")
        compose.waitForIdle()
        assertEquals(listOf(-8.0, 10.0), entry.numbers?.take(2))
        assertNull(entry.wrong)
    }

    @Test fun theTableHasEveryFunctionAndSaysWhereOneFails() {
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("X²"), colorIndex = 0))
        vm.setGraphFunction(1, GraphFunction(GraphType.Y, row("{frac:1|X}"), colorIndex = 1))
        vm.updateTableRange(TableRange(-2.0, 2.0, 1.0))
        show { TableScreen(vm, {}) }
        assertTrue(shown("−2 … 2, step 1"))
        assertEquals(2, compose.onAllNodesWithText("4").fetchSemanticsNodes().size)
        assertTrue(shown("−0.5"))
        assertTrue(shown("ERROR"))
    }

    // ---- Sheets of the keypad ------------------------------------------------------------------

    private fun typed() = RowText.structural(vm.runInput.row)

    @Test fun aFunctionIsPickedFromOptn() {
        show { RunScreen(vm, {}, {}) }
        compose.onNodeWithText("OPTN").performClick()
        compose.waitForIdle()
        press("NUM")
        assertTrue(shown("Numbers"))
        compose.onNodeWithText("GCD").performClick()
        compose.waitForIdle()
        assertEquals("GCD(", typed())
        assertFalse(shown("Numbers"))
    }

    /** One sheet opens the next, which must not go away with the first. */
    @Test fun aNewMatrixIsGivenItsSize() {
        show { RunScreen(vm, {}, {}) }
        compose.onNodeWithText("OPTN").performClick()
        compose.waitForIdle()
        press("MAT")
        compose.onNodeWithText("[▦]").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More: Columns").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Insert").performClick()
        compose.waitForIdle()
        assertEquals("{mat2x3:|||||}", typed())
    }

    @Test fun variablesShowWhatTheyHold() {
        vm.memory.variables["A"] = Value.of(42)
        show { RunScreen(vm, {}, {}) }
        compose.onNodeWithContentDescription("Variables").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("42").performClick()
        compose.waitForIdle()
        assertEquals("A", typed())
    }

    // ---- Matrix -------------------------------------------------------------------------------

    private fun mat(rows: Int, cols: Int, vararg v: Long) = Value.Mat(rows, cols, v.map { Complex.of(it) })

    @Test fun aMatrixIsTypedInAndExplained() {
        show { MatrixScreen(vm, {}) }
        press("Mat A")
        open("Mat A row 1 column 1: 0")
        type("1"); type("2"); type("3"); type("4")
        assertEquals(mat(2, 2, 1, 2, 3, 4), vm.memory.getMatrix('A'))
        assertFalse("the last entry closes the keypad", spoken("Execute"))
        assertTrue(spoken("Determinant = −2"))
        assertTrue(spoken("Trace = 5"))
        assertTrue(spoken("Rank = 2"))
        assertTrue(spoken("Inverse"))
    }

    /** Exact where it can be: the golden ratio, and i for a quarter turn. */
    @Config(qualifiers = "w411dp-h1700dp-xhdpi")
    @Test fun eigenvaluesOfAMatrix() {
        vm.memory.setMatrix('A', mat(2, 2, 1, 1, 1, 0))
        show { MatrixScreen(vm, {}) }
        compose.onNodeWithText("Mat A").performClick()
        compose.waitForIdle()
        assertTrue(spoken("λ₁ = (1−√5)/2") || spoken("λ₁ = (1−√(5))/2"))
        assertTrue(spoken("v₂ = "))
        vm.memory.setMatrix('A', mat(2, 2, 0, -1, 1, 0))
        compose.waitForIdle()
        assertTrue(spoken("λ₁ = i"))
        vm.memory.setMatrix('A', mat(2, 2, 3, 0, 0, 3))
        compose.waitForIdle()
        assertTrue(spoken("λ = 3"))
        compose.onNodeWithText("counts 2 times").assertExists()
    }

    @Test fun aSingularMatrixHasNoInverse() {
        vm.memory.setMatrix('B', mat(3, 3, 1, 2, 3, 4, 5, 6, 7, 8, 9))
        show { MatrixScreen(vm, {}) }
        press("Mat B")
        assertTrue(spoken("Determinant = 0"))
        assertTrue(spoken("Rank = 2"))
        assertTrue(shown("the determinant is 0"))
    }

    // ---- Statistics ---------------------------------------------------------------------------

    private fun list(n: Int, vararg v: Long) = vm.memory.setList(n, Value.Lst(v.map { Complex.of(it) }))
    private fun items(n: Int) = vm.memory.getList(n)!!.items.map { it.re.toDouble().toInt() }

    @Test fun sortingKeepsEachRowTogether() {
        list(1, 3, 1, 2); list(2, 30, 10, 20); list(4, 9, 7, 8)
        show { StatScreen(vm, {}, {}) }
        compose.onNode(hasText("List 1") and hasClickAction()).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sort, smallest first").performClick()
        compose.waitForIdle()
        assertEquals(listOf(1, 2, 3), items(1))
        assertEquals("the y values go with their x values", listOf(10, 20, 30), items(2))
        assertEquals("a list that is not in use stays", listOf(9, 7, 8), items(4))
    }

    @Test fun aRegressionIsWorkedOutAndCopied() {
        list(1, 1, 2, 3, 4); list(2, 5, 7, 9, 11)
        show { StatScreen(vm, {}, {}) }
        compose.onNodeWithText("Reg").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Linear ax+b", substring = true).performClick()
        compose.waitForIdle()
        assertTrue(spoken("a = 2"))
        assertTrue(spoken("b = 3"))
        press("Copy to Y=")
        assertEquals(1.0, evaluated(vm.graphFunctions[0].expr, -1), 1e-9)
    }

    /** The value of a function of X at [x]. */
    private fun evaluated(f: MathRow, x: Long): Double {
        vm.memory.setVar("X", Value.of(x))
        return (vm.evaluateCell(f).getOrThrow() as Value.Num).z.re.toDouble()
    }

    /** Numbers near the largest there are overflow on the way; the modes say so and carry on. */
    @Test fun hugeNumbersDoNotStopTheStatistics() {
        val huge = listOf(9e99, -8e99, 7e99, 5e99, -3e99, 9e98)
        vm.memory.setList(1, Value.Lst(huge.map(Complex::approx)))
        vm.memory.setList(2, Value.Lst(huge.reversed().map(Complex::approx)))
        show { StatScreen(vm, {}, {}) }
        compose.onNodeWithText("Reg").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Quartic", substring = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Math ERROR", substring = true).assertExists()
    }

    @Test fun hugeNumbersDoNotStopTheMatrix() {
        vm.memory.setMatrix('A', Value.Mat.build(4, 4) { r, c -> Complex.approx(if (r == c) 9e99 else 1.5) })
        show { MatrixScreen(vm, {}) }
        press("Mat A")
        assertTrue(spoken("Determinant = Math ERROR"))
        assertTrue(spoken("Trace = 3.6"))
    }

    @Test fun anEmptyListIsSaid() {
        show { StatScreen(vm, {}, {}) }
        compose.onNodeWithText("1-Var").performClick()
        compose.waitForIdle()
        assertTrue(shown("List 1 is empty"))
    }

    // ---- Base-N -------------------------------------------------------------------------------

    private fun key(text: String) {
        compose.onAllNodes(hasText(text) and hasClickAction()).onLast().performClick()
        compose.waitForIdle()
    }

    @Test fun everyBaseFollowsEveryKey() {
        show { BaseNScreen(vm, {}) }
        key("2"); key("5"); key("5")
        assertTrue(spoken("Hex 000000FF"))
        assertTrue(spoken("Oct 00000000377"))
        // Half an expression changes nothing yet.
        key("+")
        assertTrue(spoken("Hex 000000FF"))
        key("1")
        assertTrue(spoken("Hex 00000100"))
        // The other base takes the number along, in its own writing.
        compose.onAllNodes(hasText("Hex") and hasClickAction()).onFirst().performClick()
        compose.waitForIdle()
        assertTrue(shown("100▏"))
        assertTrue(spoken("Dec 256"))
        key("EXE")
        assertTrue(shown("Ans = 100"))
        key("AC")
        assertFalse(spoken("Dec 256"))
    }

    @Test fun aMistakeInBaseNIsSaid() {
        show { BaseNScreen(vm, {}) }
        key("7"); key("×"); key("EXE")
        assertTrue(shown("Syntax ERROR"))
        key("6")
        assertFalse(shown("Syntax ERROR"))
        assertTrue(spoken("Dec 42"))
    }
}
