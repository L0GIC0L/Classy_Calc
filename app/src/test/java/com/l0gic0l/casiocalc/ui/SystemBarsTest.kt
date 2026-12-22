package com.l0gic0l.casiocalc.ui

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.casiocalc.data.GraphFunction
import com.l0gic0l.casiocalc.data.GraphType
import com.l0gic0l.casiocalc.data.UiPrefs
import com.l0gic0l.casiocalc.math.TestRows.row
import com.l0gic0l.casiocalc.ui.menu.calculatorCount
import com.l0gic0l.casiocalc.ui.menu.subApps
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What the phone itself draws at the bottom of the screen: a page runs on under the navigation bar and
 * its last row can be scrolled clear of it, a keypad stands above it, and Android's keyboard takes its
 * room once.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class SystemBarsTest {
    @get:Rule val compose = createComposeRule()
    private val vm by lazy { CalcViewModel(ApplicationProvider.getApplicationContext<Application>()).apply { updatePrefs { UiPrefs(dynamicColor = false) } } }

    private val height = 1782f
    private val bar = 48

    private fun show(keyboard: Int = 0, content: @Composable () -> Unit) = compose.setContent {
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bar))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
            .build()
        DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content = content)
    }

    private fun bottomOfTheList() = compose.onNode(hasScrollToNodeAction()).fetchSemanticsNode().boundsInRoot.bottom

    @Test fun theMenuSearchReachesTheKeyboard() {
        show(keyboard = 600) { CasioCalcApp(vm) }
        compose.onNodeWithText("Search $calculatorCount calculators").performClick()
        compose.onNodeWithContentDescription("Search calculators").performTextInput("po")
        compose.waitForIdle()
        assertEquals(height - 600, bottomOfTheList(), 1f)
    }

    @Test fun theSettingsSearchReachesTheKeyboard() {
        vm.updatePrefs { it.startingOn("settings") }
        show(keyboard = 600) { CasioCalcApp(vm) }
        compose.onNodeWithText("Search settings").performClick()
        compose.onNodeWithContentDescription("Search settings").performTextInput("colour")
        compose.waitForIdle()
        assertEquals(height - 600, bottomOfTheList(), 1f)
    }

    @Test fun pagesRunOnUnderTheNavigationBar() {
        val upright = SemanticsMatcher("scrolls up and down") { SemanticsProperties.VerticalScrollAxisRange in it.config && SemanticsActions.ScrollBy in it.config }
        var id by mutableStateOf("")
        show { key(id) { CasioCalcApp(vm) } }
        vm.setGraphFunction(0, GraphFunction(GraphType.Y, row("2sin(X)"), colorIndex = 0))
        val faults = mutableListOf<String>()
        // These end in a keypad or a row of tools.
        for (page in listOf("") + subApps.map { it.id } - setOf("run", "basen", "stat")) {
            vm.updatePrefs { it.startingOn(page) }
            id = page
            compose.waitForIdle()
            val pages = compose.onAllNodes(upright)
            val nodes = pages.fetchSemanticsNodes()
            val at = nodes.indices.maxByOrNull { nodes[it].boundsInRoot.bottom }
            if (at == null) {
                faults += "$page has no page"
                continue
            }
            val end = nodes[at].boundsInRoot.bottom
            if (end != height && nodes[at].config.getOrNull(SemanticsProperties.VerticalScrollAxisRange)!!.maxValue() > 0f) faults += "$page is cut off at $end"
            pages[at].performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 100_000f) }
            compose.waitForIdle()
            val lowest = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().maxOf { it.boundsInRoot.bottom }
            if (lowest > height - bar + 1) faults += "$page ends at $lowest, under the bar"
        }
        assertEquals("", faults.joinToString("\n"))
    }

    @Test fun keypadsStandAboveTheNavigationBar() {
        var id by mutableStateOf("")
        show { key(id) { CasioCalcApp(vm) } }
        fun gap(app: String, open: () -> Unit = {}): Float {
            vm.updatePrefs { it.startingOn(app) }
            id = app
            compose.waitForIdle()
            open()
            compose.waitForIdle()
            return height - bar - compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().maxOf { it.boundsInRoot.bottom }
        }
        val gaps = mapOf(
            "run" to gap("run"),
            "basen" to gap("basen"),
            "the tools of stat" to gap("stat"),
            // Here the keypad comes up over a page, or in place of the tools.
            "stat" to gap("stat") { compose.onAllNodesWithText("+").onFirst().performClick(); compose.onNodeWithContentDescription("Execute").assertExists() },
            "triangle" to gap("triangle") { compose.onNodeWithContentDescription("Side a: empty").performClick() },
            "integral" to gap("integral") { compose.onNodeWithContentDescription("Integrate: empty").performClick() },
        )
        // Clear of the bar, and not by the height of another one.
        assertEquals(emptyMap<String, Float>(), gaps.filterValues { it !in -1f..40f })
    }
}
