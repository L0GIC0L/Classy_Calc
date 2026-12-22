package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.Codec
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.math.format.RowText
import com.l0gic0l.casiocalc.math.num.Value
import com.l0gic0l.casiocalc.ui.equation.EquationScreen
import com.l0gic0l.casiocalc.ui.recursion.RecursionScreen
import com.l0gic0l.casiocalc.ui.theme.CasioCalcTheme
import com.l0gic0l.casiocalc.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The modes with tables and editors of their own: Equation and Recursion. */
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
}
